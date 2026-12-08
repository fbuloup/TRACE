# Copyright or (c) or Copr. Institut des Sciences du Mouvement (CNRS & Aix Marseille Universite)
# This software is governed by the CeCILL-B license under French law (see the LICENCE file
# at the root of the repository or http://www.cecill.info).
# Contributors:
#  - Frank Buloup - frank.buloup@univ-amu.fr - initial API and implementation [08/12/2026]

"""
Minimal ADbasic interpreter used to check the TRACE bench programs without ADwin hardware.

It only supports the subset of ADbasic used by these programs (#Define, Dim, Init:/Event:/Finish:,
If/Else/EndIf, For/Next, Do/Until, Inc, Par_n, FPar_n, Data_n, integer arithmetic on 32 bits,
And/Or/XOr/Shift_Left/Shift_Right). The hardware functions (CAN, RSxxx, timer) are supplied by the
caller as Python callables. It is a test tool, not a faithful model of the ADwin compiler.
"""
import re

KEYWORD_FUNCTIONS = {"Shift_Left": "_shl", "Shift_Right": "_shr"}


def _s32(v):
    v = int(v) & 0xFFFFFFFF
    return v - (1 << 32) if v & 0x80000000 else v


class Program:
    def __init__(self, source, hardware):
        self.defines = {}
        self.arrays = set()
        self.sections = {}
        self.env = {"_shl": lambda v, n: _s32(int(v) << int(n)), "_shr": lambda v, n: (int(v) & 0xFFFFFFFF) >> int(n)}
        self.env.update(hardware)
        self.env["CAN_Msg"] = [0] * 10
        self.env["Processdelay"] = 0
        for i in range(1, 81):
            self.env[f"Par_{i}"] = 0
            self.env[f"FPar_{i}"] = 0.0
        self._compile(source)

    # ---------------------------------------------------------------- translation
    def _expr(self, text):
        text = re.sub(r"\b([0-9][0-9A-Fa-f]*)h\b", lambda m: str(int(m.group(1), 16)), text)
        for name, value in self.defines.items():
            text = re.sub(rf"\b{name}\b", f"({value})", text)
        text = re.sub(r"\bXOr\b", "^", text, flags=re.I)
        text = re.sub(r"\bAnd\b", "&", text, flags=re.I)
        text = re.sub(r"\bOr\b", "|", text, flags=re.I)
        text = text.replace("<>", "!=")
        text = re.sub(r"(?<![<>=!])=(?!=)", "==", text)
        for name, py in KEYWORD_FUNCTIONS.items():
            text = re.sub(rf"\b{name}\b", py, text, flags=re.I)
        return text

    def _compile(self, source):
        section, lines, indent = None, [], 1
        for raw in source.splitlines():
            line = raw.split("'")[0].strip()
            if not line or re.match(r"(?i)^rem\b", line) or line.lower().startswith("#include"):
                continue
            m = re.match(r"(?i)^#define\s+(\w+)\s+(.+)$", line)
            if m:
                self.defines[m.group(1)] = self._expr(m.group(2))
                continue
            m = re.match(r"(?i)^dim\s+(.+?)\s+as\s+(long|float)$", line)
            if m:
                for item in m.group(1).split(","):
                    item = item.strip()
                    a = re.match(r"(\w+)\[(.+)\]", item)
                    if a:
                        self.arrays.add(a.group(1))
                        size = eval(self._expr(a.group(2)))
                        self.env[a.group(1)] = [0] * (size + 1)
                    else:
                        self.env[item] = 0
                continue
            m = re.match(r"^(\w+):$", line)
            if m:
                if section:
                    self.sections[section] = "\n".join(lines) or "  pass"
                section, lines, indent = m.group(1).lower(), [], 1
                continue
            pad = "  " * indent
            if m := re.match(r"(?i)^if\s*(.+)\s+then$", line):
                lines.append(f"{pad}if {self._expr(m.group(1))}:"); indent += 1
            elif re.match(r"(?i)^else$", line):
                lines.append(f"{'  ' * (indent - 1)}else:")
            elif re.match(r"(?i)^endif$", line):
                lines.append(f"{pad}pass"); indent -= 1
            elif m := re.match(r"(?i)^for\s+(\w+)\s*=\s*(.+?)\s+to\s+(.+)$", line):
                lines.append(f"{pad}for {m.group(1)} in range(int({self._expr(m.group(2))}), int({self._expr(m.group(3))}) + 1):"); indent += 1
            elif re.match(r"(?i)^next\b", line):
                lines.append(f"{pad}pass"); indent -= 1
            elif re.match(r"(?i)^do$", line):
                lines.append(f"{pad}while True:"); indent += 1
            elif m := re.match(r"(?i)^until\s*(.+)$", line):
                lines.append(f"{pad}if {self._expr(m.group(1))}: break"); indent -= 1
            elif m := re.match(r"(?i)^inc\((.+)\)$", line):
                lines.append(f"{pad}{m.group(1)} = _s32({m.group(1)} + 1)")
            elif m := re.match(r"^([\w\[\]+\-* ]+?)\s*=\s*(.+)$", line):
                target, value = m.group(1), self._expr(m.group(2))
                if target.startswith("FPar_"):
                    lines.append(f"{pad}{target} = float({value})")
                else:
                    lines.append(f"{pad}{target} = _s32({value})")
            else:
                lines.append(f"{pad}{self._expr(line)}")
        if section:
            self.sections[section] = "\n".join(lines) or "  pass"
        self.env["_s32"] = _s32
        self.code = {}
        for name, body in self.sections.items():
            src = f"def _{name}():\n  global " + ", ".join(k for k in self.env if not k.startswith("_")) + "\n" + body + "\n"
            exec(compile(src, f"<{name}>", "exec"), self.env)
            self.code[name] = self.env[f"_{name}"]

    # ---------------------------------------------------------------- execution
    def run(self, section):
        if section in self.code:
            self.code[section]()

    def define(self, name):
        return eval(self.defines[name], {})

    def __getitem__(self, name):
        return self.env[name]
