; The boot program of the computer: what a cold boot puts at $400. It reads the disk in the drive, sector after sector,
; to $500 until the drive answers an error, and jumps there. Bytes 0 and 1 of the memory hold the bus addresses of the
; drive and of the monitor; $1FF down is the data stack and $2FF down the return stack.
;
; Built by: python3 -I tools/redpower-asm.py tools/redpower-forth/boot.s -o src/main/resources/data/good-old-times/redpower/boot.bin

bus = $300              ; where the 256 registers of the device spoken to show
load = $500

sector = bus + 128      ; the drive: its buffer is at 0, the sector's number here
command = bus + 130     ; what to do; then 0 = done, 255 = error
read_sector = 4

    .org $400
start:
    clc
    xce                 ; out of emulation
    rep #$30
    .a16
    .x16
    lda #bus
    mmu #1
    lda #start          ; what another computer sees of this one
    mmu #3
    mmu #4
    lda #load           ; where a start goes from now on, when the computer is running
    mmu #6
    sep #$20
    .a8
    lda 0
    mmu #0
    mmu #2
again:
    ldx #load
    stz sector
    stz sector + 1
@next:
    lda #read_sector
    sta command
@wait:
    wai
    lda command
    beq @copy
    cmp #read_sector
    beq @wait
    cpx #load           ; an error in the first sector: no disk yet
    beq again
    jmp load
@copy:
    ldy #0
@byte:
    lda bus,y
    sta 0,x
    inx
    iny
    cpy #128
    bne @byte
    inc sector
    bne @more
    inc sector + 1
@more:
    cpx #0              ; the memory ends here
    bne @next
    jmp load
