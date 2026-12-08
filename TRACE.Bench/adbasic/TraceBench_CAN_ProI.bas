REM Copyright or (c) or Copr. Institut des Sciences du Mouvement (CNRS & Aix Marseille Universite)
REM This software is governed by the CeCILL-B license under French law (see the LICENCE file
REM at the root of the repository or http://www.cecill.info).
REM Contributors:
REM  - Frank Buloup - frank.buloup@univ-amu.fr - initial API and implementation [08/12/2026]
REM
REM =============================================================================
REM TRACE - Step 0 bench : CAN reception on ADwin Pro I with a Pro-CAN module (main T11 processor only)
REM Sender : java -jar trace-bench.jar can --ids <NB_OBJECTS> --base-id <BASE_ID> --rate <Hz>
REM =============================================================================
REM Message object k (1..NB_OBJECTS) receives the identifier BASE_ID + k - 1.
REM Data bytes 1..4 of each frame : 32 bits sequence number of its identifier,
REM incremented by one by the sender for each frame of this identifier.
REM
REM Results per message object k (arrays indexed 1..15) :
REM   Data_1[k] frames read
REM   Data_2[k] frames lost (gaps in the sequence numbers)
REM   Data_3[k] MsgLst flags (a frame overwrote another one not yet read)
REM   Data_4[k] last sequence number
REM   Data_5[k] max interval between 2 frames read (timer ticks, 3.3 ns with T11)
REM   Data_6[k] time of the last frame read (timer ticks)
REM   Data_7[k] frames with an unexpected identifier or length
REM   Data_8[k] sequence numbers going backwards (sender restarted)
REM Totals :
REM   Par_10 frames read           Par_11 frames lost       Par_12 MsgLst flags
REM   Par_13 max frames read in one event
REM   Par_14 max event duration (ticks), FPar_14 same in microseconds
REM   Par_19 Set_CAN_Baudrate return value (0 = baud rate accepted)
REM   Par_20 events                FPar_20 process frequency (Hz)
REM =============================================================================

#Include ADWPEXT.INC

REM ----- Configuration ----------------------------------------------------------
#Define CAN_MODULE    1           ' module address of the Pro-CAN module
#Define CAN_IF        1           ' CAN interface of the module (1 or 2)
#Define NB_OBJECTS    12          ' message objects used (1..15) = --ids of the sender
#Define BASE_ID       256         ' identifier of message object 1 = --base-id (0x100)
#Define BAUDRATE      1000000     ' bit/s = --bitrate
#Define EVENT_FREQ    5000        ' process frequency (Hz)
#Define CPU_CLOCK     300000000   ' T11 : 300 MHz (Processdelay and Read_Timer unit 3.3 ns)
#Define CHECK_MSGLST  1           ' 1 : read the MsgLst flag of each object (1 more register access per object)
REM ------------------------------------------------------------------------------

Dim Data_1[15] As Long
Dim Data_2[15] As Long
Dim Data_3[15] As Long
Dim Data_4[15] As Long
Dim Data_5[15] As Long
Dim Data_6[15] As Long
Dim Data_7[15] As Long
Dim Data_8[15] As Long
Dim k, id, valid, seq, gap, dt, ctrl, nread, t0, t1 As Long

Init:
  Processdelay = CPU_CLOCK / EVENT_FREQ
  FPar_20 = EVENT_FREQ
  For k = 1 To 15
    Data_1[k] = 0
    Data_2[k] = 0
    Data_3[k] = 0
    Data_4[k] = 0
    Data_5[k] = 0
    Data_6[k] = 0
    Data_7[k] = 0
    Data_8[k] = 0
  Next k
  Par_10 = 0
  Par_11 = 0
  Par_12 = 0
  Par_13 = 0
  Par_14 = 0
  FPar_14 = 0
  Par_20 = 0
  
  Init_CAN(CAN_MODULE, CAN_IF)
  Par_19 = Set_CAN_Baudrate(CAN_MODULE, CAN_IF, BAUDRATE)
  REM Global mask for standard identifiers (AN82527 registers 06h-07h) :
  REM all 11 bits must match, so that message object k only receives BASE_ID + k - 1
  Set_CAN_Reg(CAN_MODULE, CAN_IF, 6, 0FFh)
  Set_CAN_Reg(CAN_MODULE, CAN_IF, 7, 0E0h)
  For k = 1 To NB_OBJECTS
    En_Receive(CAN_MODULE, CAN_IF, k, BASE_ID + k - 1, 0)
  Next k

Event:
  t0 = Read_Timer()
  Inc(Par_20)
  nread = 0
  For k = 1 To NB_OBJECTS
    If (CHECK_MSGLST = 1) Then
      REM Control register 1 of message object k (address k*10h + 1), bits 3-2 = MsgLst
      ctrl = Get_CAN_Reg(CAN_MODULE, CAN_IF, k * 16 + 1)
      If ((Shift_Right(ctrl, 2) And 3) = 2) Then
        Data_3[k] = Data_3[k] + 1
        Inc(Par_12)
        REM Reset MsgLst only (01b), leave the other flags unchanged (11b)
        Set_CAN_Reg(CAN_MODULE, CAN_IF, k * 16 + 1, 0F7h)
      EndIf
    EndIf
    id = Read_Msg_Con(CAN_MODULE, CAN_IF, k)
    If (id > 0) Then
      Inc(nread)
      valid = 0
      If (id = BASE_ID + k - 1) Then
        If (CAN_Msg[9] = 8) Then
          valid = 1
        EndIf
      EndIf
      If (valid = 1) Then
        seq = Shift_Left(CAN_Msg[1], 24) + Shift_Left(CAN_Msg[2], 16) + Shift_Left(CAN_Msg[3], 8) + CAN_Msg[4]
        If (Data_1[k] > 0) Then
          gap = seq - Data_4[k]
          If (gap > 1) Then
            Data_2[k] = Data_2[k] + gap - 1
            Par_11 = Par_11 + gap - 1
          EndIf
          If (gap < 1) Then
            Data_8[k] = Data_8[k] + 1
          EndIf
          dt = t0 - Data_6[k]
          If (dt > Data_5[k]) Then
            Data_5[k] = dt
          EndIf
        EndIf
        Data_4[k] = seq
        Data_6[k] = t0
        Data_1[k] = Data_1[k] + 1
        Inc(Par_10)
      Else
        Data_7[k] = Data_7[k] + 1
      EndIf
    EndIf
  Next k
  If (nread > Par_13) Then
    Par_13 = nread
  EndIf
  t1 = Read_Timer() - t0
  If (t1 > Par_14) Then
    Par_14 = t1
    FPar_14 = t1 * 1000000.0 / CPU_CLOCK
  EndIf

Finish:
  REM Nothing to do
