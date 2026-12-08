# Copyright or (c) or Copr. Institut des Sciences du Mouvement (CNRS & Aix Marseille Universite)
# This software is governed by the CeCILL-B license under French law (see the LICENCE file
# at the root of the repository or http://www.cecill.info).
# Contributors:
#  - Frank Buloup - frank.buloup@univ-amu.fr - initial API and implementation [08/12/2026]

"""
Runs the ADbasic bench programs in adbasic_sim against simulated hardware.

    python3 test_bench_programs.py [packets.bin]

packets.bin (optional) : RS485 byte stream written by "java -jar trace-bench.jar dump", so that the
ADbasic parser is checked against the bytes of the real Java encoder.
"""
import collections
import os
import re
import sys

from adbasic_sim import Program

HERE = os.path.dirname(os.path.abspath(__file__))
ADBASIC = os.path.join(HERE, "..", "adbasic")
TICKS_PER_US = 300          # T11 : 300 MHz
failures = 0


def check(what, condition, detail=""):
    global failures
    print(("[ OK ] " if condition else "[FAIL] ") + what + (f"  ({detail})" if detail else ""))
    failures += 0 if condition else 1


def load(name, **defines):
    with open(os.path.join(ADBASIC, name)) as f:
        source = f.read()
    for key, value in defines.items():
        source, n = re.subn(rf"(?m)^#Define\s+{key}\s+\S+", f"#Define {key} {value}", source)
        assert n == 1, key
    return source


class Clock:
    def __init__(self):
        self.us = 0.0

    def read_timer(self):
        self.us += 0.05
        return int(self.us * TICKS_PER_US) & 0x7FFFFFFF


# ------------------------------------------------------------------------------------- CAN
class CanController:
    """AN82527 message objects : one buffer each, NewDat / MsgLst flags, global mask."""

    def __init__(self, no_message):
        self.no_message = no_message
        self.objects = {k: dict(id=None, newdat=False, msglst=False, data=[0] * 8) for k in range(1, 16)}
        self.mask = [0, 0]
        self.first_read = {}

    def bind(self, program):
        self.msg = program["CAN_Msg"]

    def functions(self):
        return dict(Init_CAN=lambda *a: None, Set_CAN_Baudrate=lambda *a: 0, En_Receive=self.en_receive,
                    Set_CAN_Reg=self.set_reg, Get_CAN_Reg=self.get_reg, Read_Msg_Con=self.read_msg)

    def en_receive(self, *args):
        obj, identifier, _ = args[-3:]
        self.objects[obj]["id"] = identifier

    def set_reg(self, *args):
        reg, value = args[-2:]
        if reg in (6, 7):
            self.mask[reg - 6] = value
        elif reg % 16 == 1 and value == 0xF7:
            self.objects[reg // 16]["msglst"] = False

    def get_reg(self, *args):
        o = self.objects[args[-1] // 16]
        return 0xF0 | ((2 if o["msglst"] else 1) << 2) | (2 if o["newdat"] else 1)

    def read_msg(self, *args):
        obj = args[-1]
        o = self.objects[obj]
        if not o["newdat"]:
            return self.no_message
        o["newdat"] = False
        for i in range(8):
            self.msg[i + 1] = o["data"][i]
        self.msg[9] = 8
        seq = int.from_bytes(bytes(o["data"][:4]), "big")
        self.first_read.setdefault(obj, seq)
        return o["id"]

    def deliver(self, identifier, data):
        exact = self.mask == [0xFF, 0xE0]
        for k in range(1, 16):
            o = self.objects[k]
            if o["id"] is not None and (not exact or o["id"] == identifier):
                if o["newdat"]:
                    o["msglst"] = True
                o["newdat"], o["data"] = True, list(data)
                return


def run_can(name, no_message, nb_objects, ids, frames, rate, event_freq, seconds=1.0, extra=None):
    clock, can = Clock(), CanController(no_message)
    defines = dict(NB_OBJECTS=nb_objects, EVENT_FREQ=event_freq, **(extra or {}))
    hardware = dict(Read_Timer=clock.read_timer, **can.functions())
    program = Program(load(name, **defines), hardware)
    can.bind(program)
    program.run("init")
    base = program.define("BASE_ID")
    # time ordered list of (time in us, identifier, data) : frames of one period are back-to-back (135 us)
    sequences, timeline = collections.Counter(), []
    for p in range(int(seconds * rate)):
        for j in range(frames):
            k = j % ids
            sequences[k] += 1
            timeline.append((p * 1e6 / rate + j * 135, base + k, list(sequences[k].to_bytes(4, "big")) + [0, 0, 0, 0]))
    event_period, i = 1e6 / event_freq, 0
    for e in range(int(seconds * event_freq) + 2):
        clock.us = e * event_period
        while i < len(timeline) and timeline[i][0] <= clock.us:
            can.deliver(timeline[i][1], timeline[i][2])
            i += 1
        program.run("event")
    return program, can, sum(sequences.values())


def can_tests(name, no_message, extra=None):
    print(f"--- {name}")
    p, can, sent = run_can(name, no_message, nb_objects=12, ids=12, frames=12, rate=200, event_freq=5000, extra=extra)
    check("12 identifiers x 200 Hz, process 5 kHz : every frame read", p["Par_10"] == sent, f"{p['Par_10']} / {sent}")
    check("  no frame lost, no MsgLst, no wrong frame", p["Par_11"] == 0 and p["Par_12"] == 0 and sum(p["Data_7"]) == 0)
    check("  12 frames read in one event at most", p["Par_13"] <= 12, f"Par_13 = {p['Par_13']}")
    check("  max interval between 2 frames ~ 5 ms", abs(max(p["Data_5"]) / TICKS_PER_US - 5000) < 250, f"{max(p['Data_5']) / TICKS_PER_US:.0f} us")

    p, can, sent = run_can(name, no_message, nb_objects=12, ids=12, frames=12, rate=200, event_freq=500, extra=extra)
    check("process 500 Hz (2 ms) faster than the period of each identifier (5 ms) : no loss", p["Par_11"] == 0, f"lost {p['Par_11']}")

    p, can, sent = run_can(name, no_message, nb_objects=1, ids=1, frames=12, rate=200, event_freq=1000, extra=extra)
    first, last = can.first_read[1], p["Data_4"][1]
    check("1 message object, 12 frames per period (old design) : losses are detected", p["Par_11"] > 0 and p["Par_12"] > 0,
          f"read {p['Par_10']}, lost {p['Par_11']}, MsgLst {p['Par_12']}")
    check("  read + lost = every frame between the first and the last one read", p["Par_10"] + p["Par_11"] == last - first + 1)
    check("  MsgLst <= lost", p["Par_12"] <= p["Par_11"])


# ------------------------------------------------------------------------------------- RS485
class Uart:
    """TL16C754 input FIFO (64 bytes) fed at line speed."""

    def __init__(self, clock, baud):
        self.clock, self.byte_us = clock, 10e6 / baud
        self.fifo, self.pending, self.overruns = collections.deque(), collections.deque(), 0

    def send(self, start_us, data):
        t = max(start_us, self.pending[-1][0] if self.pending else 0)
        for b in data:
            t += self.byte_us
            self.pending.append((t, b))

    def _arrive(self):
        while self.pending and self.pending[0][0] <= self.clock.us:
            b = self.pending.popleft()[1]
            if len(self.fifo) < 64:
                self.fifo.append(b)
            else:
                self.overruns += 1

    def read_fifo(self, channel):
        self.clock.us += 0.5
        self._arrive()
        return self.fifo.popleft() if self.fifo else -1


def encode(seq, payload):
    tab = []
    for i in range(256):
        c = i
        for _ in range(8):
            c = ((c << 1) ^ 7) & 0xFF if c & 0x80 else (c << 1) & 0xFF
        tab.append(c)
    body = [0x7E, payload, seq & 0xFF] + list((1000 * seq).to_bytes(4, "big")) + [(k + seq) & 0xFF for k in range(4, payload)]
    crc = 0
    for b in body:
        crc = tab[crc ^ b]
    return [0xA5] + body + [crc]


def run_rs485(packets, rate, event_freq, baud=2304000, per_period=1, cap=None):
    clock = Clock()
    uart = Uart(clock, baud)
    defines = dict(EVENT_FREQ=event_freq, RS_BAUD=baud)
    if cap:
        defines["MAX_BYTES_PER_EVENT"] = cap
    hardware = dict(Read_Timer=clock.read_timer, Read_Fifo=uart.read_fifo, RS_Reset=lambda: None,
                    RS_Init=lambda *a: None, RS485_Send=lambda *a: None, Get_RS=lambda a: 0)
    program = Program(load("TraceBench_RS485_GoldII.bas", **defines), hardware)
    program.run("init")
    for n in range(0, len(packets), per_period):
        uart.send(n // per_period * 1e6 / rate, [b for pkt in packets[n:n + per_period] for b in pkt])
    end = uart.pending[-1][0] + 1000
    e = 0
    while clock.us < end:
        clock.us = max(clock.us, e * 1e6 / event_freq)
        program.run("event")
        e += 1
    return program, uart


def rs485_tests(dump_file):
    print("--- TraceBench_RS485_GoldII.bas")
    if dump_file:
        data = list(open(dump_file, "rb").read())
        packets, i = [], 0
        while i < len(data):
            packets.append(data[i:i + data[i + 2] + 5])
            i += data[i + 2] + 5
        source = "bytes written by trace-bench.jar dump"
    else:
        packets = [encode(s, 74) for s in range(800)]
        source = "Python encoder"
    print(f"    {len(packets)} packets of {len(packets[0])} bytes ({source})")
    n = len(packets)
    p, uart = run_rs485(packets, rate=800, event_freq=10000)
    check("2304000 baud, 800 packets/s, process 10 kHz : every packet valid", p["Par_10"] == n, f"{p['Par_10']} / {n}")
    check("  no loss, no CRC error, no discarded byte, no UART overrun",
          p["Par_11"] + p["Par_12"] + p["Par_13"] + p["Par_14"] + uart.overruns == 0)
    check("  sender time of the last packet decoded", p["Par_22"] == 1000 * (n - 1), f"Par_22 = {p['Par_22']}")
    check("  64 bytes max read in one event", p["Par_15"] <= 64, f"Par_15 = {p['Par_15']}")

    p, uart = run_rs485(packets, rate=800, event_freq=2000)
    check("process 2 kHz (500 us > 278 us) : UART overruns are detected as lost packets / CRC errors",
          uart.overruns > 0 and p["Par_11"] + p["Par_12"] > 0 and p["Par_10"] < n,
          f"valid {p['Par_10']}, lost {p['Par_11']}, CRC {p['Par_12']}, overrun bytes {uart.overruns}")

    p, uart = run_rs485(packets, rate=200, event_freq=5000, baud=1152000, per_period=4)
    check("1152000 baud, 4 packets per write at 200 Hz, process 5 kHz : every packet valid",
          p["Par_10"] == n and uart.overruns == 0, f"{p['Par_10']} / {n}, max bytes per event {p['Par_15']}")

    p, uart = run_rs485(packets, rate=800, event_freq=10000, cap=8)
    check("MAX_BYTES_PER_EVENT = 8 : capped events are counted (Par_16)", p["Par_16"] > 0, f"Par_16 = {p['Par_16']}")


if __name__ == "__main__":
    can_tests("TraceBench_CAN_GoldII.bas", -1)
    can_tests("TraceBench_CAN_ProI.bas", 0)
    rs485_tests(sys.argv[1] if len(sys.argv) > 1 else None)
    print("SIMULATION OK" if failures == 0 else f"SIMULATION FAILED ({failures})")
    sys.exit(1 if failures else 0)
