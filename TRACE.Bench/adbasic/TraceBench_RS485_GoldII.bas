REM Copyright or (c) or Copr. Institut des Sciences du Mouvement (CNRS & Aix Marseille Universite)
REM This software is governed by the CeCILL-B license under French law (see the LICENCE file
REM at the root of the repository or http://www.cecill.info).
REM Contributors:
REM  - Frank Buloup - frank.buloup@univ-amu.fr - initial API and implementation [08/12/2026]
REM
REM =============================================================================
REM TRACE - Step 0 bench : RS485 reception on ADwin Gold II (main T11 processor only)
REM Sender : java -jar trace-bench.jar rs485 --port <COMx> --baud <RS_BAUD> --rate <Hz> --payload <n>
REM =============================================================================
REM Packet : [SYNC 0A5h][TYPE][LEN][SEQ][payload : LEN bytes][CRC-8]
REM   SEQ   : 8 bits counter, incremented by one for each packet
REM   CRC-8 : polynomial 07h, initial value 0, over TYPE, LEN, SEQ and the payload
REM   payload bytes 1..4 : sender time in microseconds (32 low bits)
REM The UART input FIFO only holds 64 bytes : it must be emptied by the process before
REM it overflows (278 us at 2304000 baud, 555 us at 1152000 baud).
REM
REM Results :
REM   Par_10 valid packets          Par_11 packets lost (gaps in SEQ)
REM   Par_12 CRC errors             Par_13 bytes discarded while searching SYNC
REM   Par_14 length errors (LEN > MAX_PAYLOAD)
REM   Par_15 max bytes read in one event
REM   Par_16 events that stopped at MAX_BYTES_PER_EVENT (input FIFO maybe not empty)
REM   Par_17 overrun errors read in the line status register (if LSR_ADDRESS >= 0)
REM   Par_18 max event duration (ticks, 3.3 ns), FPar_18 same in microseconds
REM   Par_20 events                 Par_21 bytes read
REM   Par_22 sender time (us) of the last valid packet
REM   FPar_20 process frequency (Hz)
REM =============================================================================

#Include ADwinGoldII.inc

REM ----- Configuration ----------------------------------------------------------
#Define RS_CHANNEL            1           ' RSxxx interface (1 or 2)
#Define RS_BAUD               2304000     ' baud = --baud of the sender (RS485 : 35 .. 2304000)
#Define EVENT_FREQ            10000       ' process frequency (Hz)
#Define CPU_CLOCK             300000000   ' T11 : 300 MHz (Processdelay and Read_Timer unit 3.3 ns)
#Define MAX_BYTES_PER_EVENT   128         ' max Read_Fifo calls per event (bounds the event duration)
#Define MAX_PAYLOAD           250         ' same value as Rs485BenchPacket.MAX_PAYLOAD
#Define LSR_ADDRESS           -1          ' Get_RS address of the line status register of RS_CHANNEL, -1 : not read
REM ------------------------------------------------------------------------------

Dim crctab[256] As Long
Dim b, n, i, j, c, state, crc, plen, pseq, idx, lastseq, rxtime, lsr, t0, t1 As Long

Init:
  Processdelay = CPU_CLOCK / EVENT_FREQ
  FPar_20 = EVENT_FREQ
  REM CRC-8 table : crctab[v + 1] = CRC of the byte v
  For i = 0 To 255
    c = i
    For j = 1 To 8
      If ((c And 80h) > 0) Then
        c = (Shift_Left(c, 1) XOr 07h) And 0FFh
      Else
        c = Shift_Left(c, 1) And 0FFh
      EndIf
    Next j
    crctab[i + 1] = c
  Next i
  state = 0
  crc = 0
  plen = 0
  pseq = 0
  idx = 0
  lastseq = 0
  rxtime = 0
  Par_10 = 0
  Par_11 = 0
  Par_12 = 0
  Par_13 = 0
  Par_14 = 0
  Par_15 = 0
  Par_16 = 0
  Par_17 = 0
  Par_18 = 0
  FPar_18 = 0
  Par_20 = 0
  Par_21 = 0
  Par_22 = 0

  RS_Reset()
  REM 8 data bits, no parity, 1 stop bit, RS485
  RS_Init(RS_CHANNEL, RS_BAUD, 0, 8, 0, 3)
  REM Receive only
  RS485_Send(RS_CHANNEL, 0)

Event:
  t0 = Read_Timer()
  Inc(Par_20)
  If (LSR_ADDRESS >= 0) Then
    lsr = Get_RS(LSR_ADDRESS)
    If ((lsr And 2) > 0) Then
      Inc(Par_17)
    EndIf
  EndIf
  n = 0
  b = Read_Fifo(RS_CHANNEL)
  Do
    If (b >= 0) Then
      Inc(n)
      If (state = 0) Then
        REM Waiting for SYNC
        If (b = 0A5h) Then
          crc = 0
          state = 1
        Else
          Inc(Par_13)
        EndIf
      Else
        If (state = 5) Then
          REM CRC byte
          If (b = crc) Then
            If (Par_10 > 0) Then
              j = (pseq - lastseq) And 0FFh
              If (j <> 1) Then
                Par_11 = Par_11 + ((j - 1) And 0FFh)
              EndIf
            EndIf
            lastseq = pseq
            Par_22 = rxtime
            Inc(Par_10)
          Else
            Inc(Par_12)
          EndIf
          state = 0
        Else
          crc = crctab[(crc XOr b) + 1]
          If (state = 1) Then
            REM TYPE
            state = 2
          Else
            If (state = 2) Then
              REM LEN
              If (b > MAX_PAYLOAD) Then
                Inc(Par_14)
                state = 0
              Else
                plen = b
                state = 3
              EndIf
            Else
              If (state = 3) Then
                REM SEQ
                pseq = b
                idx = 0
                rxtime = 0
                If (plen > 0) Then
                  state = 4
                Else
                  state = 5
                EndIf
              Else
                REM Payload byte
                Inc(idx)
                If (idx <= 4) Then
                  rxtime = Shift_Left(rxtime, 8) + b
                EndIf
                If (idx = plen) Then
                  state = 5
                EndIf
              EndIf
            EndIf
          EndIf
        EndIf
      EndIf
      If (n < MAX_BYTES_PER_EVENT) Then
        b = Read_Fifo(RS_CHANNEL)
      Else
        b = -2
      EndIf
    EndIf
  Until (b < 0)
  If (b = -2) Then
    Inc(Par_16)
  EndIf
  Par_21 = Par_21 + n
  If (n > Par_15) Then
    Par_15 = n
  EndIf
  t1 = Read_Timer() - t0
  If (t1 > Par_18) Then
    Par_18 = t1
    FPar_18 = t1 * 1000000.0 / CPU_CLOCK
  EndIf

Finish:
  RS485_Send(RS_CHANNEL, 3)
