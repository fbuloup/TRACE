# TRACE.Bench — étape 0 : bancs de mesure

Objectif : mesurer sur le matériel réel ce que chaque liaison supporte **avant** d'écrire le
protocole définitif (étape 2) :

| Banc | Émetteur (PC) | Récepteur (ADwin, processeur T11 seul) |
|---|---|---|
| CAN Pro I | IXXAT USB-to-CAN | `adbasic/TraceBench_CAN_ProI.bas` (module Pro-CAN) |
| CAN Gold II | IXXAT USB-to-CAN | `adbasic/TraceBench_CAN_GoldII.bas` (option CAN) |
| RS485 Gold II | adaptateur USB/RS485 FTDI | `adbasic/TraceBench_RS485_GoldII.bas` |

Ce dossier est volontairement indépendant du build Tycho : c'est un outil de mesure jetable.
Les classes réutilisables (CRC-8, paquets, budget) seront reprises dans `fr.univamu.ism.trace.core`
à l'étape 2.

## Contenu

| Élément | Rôle |
|---|---|
| `src/` | émetteur `trace-bench.jar` (Java 17+) |
| `libs/VciJava.jar` | API Java IXXAT VCI 3 (reprise de UDPIXXATDataStreamer, le pilote VCI doit être installé) |
| `libs/jssc-2.8.0.jar` | port série (bibliothèques natives Windows/Linux/macOS incluses) |
| `adbasic/` | programmes de réception ADbasic |
| `simulator/` | mini-interpréteur ADbasic + tests : vérifie les `.bas` sans ADwin |
| `build.bat`, `build.sh` | construction de `trace-bench.jar` |

## Construire et vérifier

```bat
build.bat
java -jar trace-bench.jar selftest
```

Vérification des programmes ADbasic sur matériel simulé (Python 3) :

```bash
java -jar trace-bench.jar dump --out packets.bin --count 800
python3 simulator/test_bench_programs.py packets.bin
```

Le simulateur ne modélise que le sous-ensemble d'ADbasic utilisé ici, les boîtes aux lettres
de l'AN82527 (NewDat / MsgLst, masque global) et le FIFO d'entrée de 64 octets du TL16C754.
Il ne remplace pas la compilation par l'environnement ADbasic.

## Commandes de l'émetteur

```text
java -jar trace-bench.jar can   --ids 12 --rate 200 [--frames 12] [--base-id 0x100] [--bitrate 1000000] [--duration 30]
java -jar trace-bench.jar rs485 --port COM5 --baud 2304000 --rate 800 [--payload 74] [--packets 1] [--duration 30]
java -jar trace-bench.jar budget --ids 12 --rate 200            (charge théorique du bus CAN)
java -jar trace-bench.jar budget --rs485 --rate 800 --payload 74 (charge RS485 et fréquence ADwin minimale)
java -jar trace-bench.jar ports
```

- **CAN** : à chaque période, `--frames` trames ; la trame j part avec l'identifiant
  `base-id + (j mod ids)`. Octets 0..3 = numéro de séquence 32 bits propre à chaque identifiant,
  octets 4..7 = temps émetteur en µs. Le FIFO d'émission IXXAT fait 1024 trames (`--tx-fifo`) ;
  une trame qui n'y entre pas est **comptée** (« NOT SENT »), jamais perdue en silence.
- **RS485** : à chaque période, `--packets` paquets `[A5][7E][LEN][SEQ][payload][CRC-8]` écrits
  en une seule fois. `--payload 74` ≈ 12 marqueurs × 6 octets + 2 octets.

Toutes les secondes, l'émetteur affiche le débit réel, le remplissage des FIFO, le retard maximal
de cadencement et, en CAN, l'état de ligne IXXAT (charge du bus, error warning, bus off).

## Côté ADwin

1. Ouvrir le `.bas` dans l'environnement ADbasic, régler le bloc `Configuration`
   (`#Define`), compiler, charger et démarrer le process.
2. Lancer l'émetteur avec les mêmes paramètres.
3. Lire les résultats dans la fenêtre des variables globales (Par / FPar / Data).

Résultats CAN (par objet k : `Data_1[k]` lues, `Data_2[k]` perdues, `Data_3[k]` MsgLst,
`Data_5[k]` intervalle max en ticks de 3,3 ns) et totaux :

| Variable | Signification |
|---|---|
| `Par_10` | trames lues |
| `Par_11` | trames perdues (trous dans les numéros de séquence) |
| `Par_12` | drapeaux MsgLst (trame écrasée dans l'objet avant d'être lue) |
| `Par_13` | nombre max de trames lues dans un même event |
| `Par_14` / `FPar_14` | durée max d'un event (ticks / µs) |
| `Par_19` | retour de `Set_CAN_Baudrate` (0 = accepté) |
| `Par_20` | nombre d'events |

Résultats RS485 :

| Variable | Signification |
|---|---|
| `Par_10` | paquets valides |
| `Par_11` | paquets perdus (trous dans SEQ) |
| `Par_12` | erreurs de CRC |
| `Par_13` | octets écartés en recherche de SYNC |
| `Par_15` | nombre max d'octets lus dans un event (doit rester nettement < 64) |
| `Par_16` | events arrêtés par `MAX_BYTES_PER_EVENT` |
| `Par_17` | débordements UART lus dans le LSR (si `LSR_ADDRESS` est renseigné) |
| `Par_18` / `FPar_18` | durée max d'un event (ticks / µs) |
| `Par_22` | temps émetteur (µs) du dernier paquet valide |

### Points à vérifier à la première compilation

- **Pro I** : le nom de l'include (`ADWPEXT.INC`, comme dans DOCoMETRe) et la signature de
  `Get_CAN_Reg(module, can, registre)`. Si `Get_CAN_Reg` est refusé, mettre `CHECK_MSGLST` à 0 et
  supprimer le bloc correspondant : les pertes restent visibles par les numéros de séquence.
- **CPU_CLOCK** : 300 MHz pour un T11. À adapter si le Pro I a un autre processeur.
- **LSR_ADDRESS** (RS485) : l'adresse `Get_RS` du registre d'état de ligne du canal n'est pas
  donnée par le manuel Gold II ; la chercher dans `ADwinGoldII.inc`. Laisser -1 sinon : un
  débordement du FIFO se voit de toute façon en paquets perdus et erreurs de CRC.

## Campagne de mesures proposée

Pour chaque essai : 30 s, puis noter `Par_10`, `Par_11`, `Par_12`, la durée max d'event et la
sortie de l'émetteur.

### CAN (Pro I puis Gold II), 1 Mbit/s

| # | Émetteur | ADwin | Attendu |
|---|---|---|---|
| C1 | `--ids 1 --rate 1000` | `NB_OBJECTS 1`, 5 kHz | aucune perte : valide le câblage |
| C2 | `--ids 12 --rate 200` (32 % de charge) | `NB_OBJECTS 12`, 5 kHz | aucune perte |
| C3 | `--ids 12 --rate 400` (65 %) | 12, 5 kHz | aucune perte |
| C4 | `--ids 12 --rate 500` (81 %) | 12, 5 kHz | limite du bus |
| C5 | comme C2 | 12, puis 2 kHz, 1 kHz, 500 Hz | fréquence ADwin minimale |
| C6 | `--ids 1 --frames 12 --rate 200` | `NB_OBJECTS 1`, 1 kHz | pertes de la conception actuelle (un seul objet) |
| C7 | comme C3 | 12, 5 kHz, `CHECK_MSGLST 0` | coût des accès registres (durée d'event) |

Le simulateur prévoit pour C6 environ 3 trames perdues sur 4 : c'est ce qui justifie un objet par
identifiant dans le protocole de l'étape 2.

### RS485 (Gold II)

Câblage : A–A, B–B, masse commune, terminaison 120 Ω aux deux extrémités. Adaptateur FTDI :
latency timer à 1 ms (gestionnaire de périphériques > port > paramètres avancés).

| # | Émetteur | ADwin | Attendu |
|---|---|---|---|
| R1 | `--baud 115200 --rate 100 --payload 20` | `RS_BAUD 115200`, 1 kHz | aucune perte : valide le câblage |
| R2 | `--baud 1152000 --rate 800 --payload 74` | 1152000, 5 kHz | aucune perte |
| R3 | `--baud 2304000 --rate 800 --payload 74` | 2304000, 10 kHz | aucune perte |
| R4 | comme R3 avec `--packets 4` | 2304000, 10 kHz | rafales de 316 octets |
| R5 | comme R3 | 2304000, 5 kHz puis 3,6 kHz | seuil de débordement du FIFO |
| R6 | `--baud 2304000 --rate 2000 --payload 74` | 10 kHz | débit max soutenu (69 %) |

Les vitesses non standard (1152000, 2304000) passent par le pilote FTDI ; avec une horloge de
12 MHz l'écart réel est de +0,4 % et −0,8 %, toléré par l'UART. À vérifier en R2 et R3.
