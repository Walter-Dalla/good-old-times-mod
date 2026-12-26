; The system disk of the computer: a Forth. This file is its beginning, at $500, where the boot program jumps, and the
; addresses that the Forth sources use. docs/modpack/redpower-2-forth.md says what each word does.
;
; Built by: python3 -I tools/redpower-asm.py tools/redpower-forth/system.s tools/redpower-forth/kernel.fs \
;     tools/redpower-forth/words.fs tools/redpower-forth/end.s \
;     -o src/main/resources/data/good-old-times/redpower/system_disk.img
;
; The processor runs out of emulation with every register 16 bits wide; a piece that works with bytes makes A short with
; "sep #$20" and puts it back with "rep #$20". I goes through the thread of a word, "nxt" runs its next cell and "ent"
; enters a word made of cells. The data stack is that of S, its top at 0,s; the return stack is that of R. Any word may
; change A, X, Y, D and the four cells below.

disk_byte = 0           ; the bus addresses that a cold boot leaves: of the disk drive,
terminal_byte = 1       ; and of the monitor
t0 = 2                  ; cells for a piece of machine code, never across words
t1 = 4
t2 = 6

scratch = 64            ; a number is turned into text here, from the end back
scratch_end = scratch + 20
line = 128              ; what is typed
line_size = 120
data_stack = $200
return_stack = $300
bus = $300              ; the 256 registers of the device spoken to
system = $500

; The monitor
row = bus               ; the row seen at cells
cursor = bus + 1        ; the column, and after it the row
key_read = bus + 4      ; where the next key is read, and after it where the next one goes
key_write = bus + 5
key = bus + 6
blit = bus + 7          ; 1 fills and 3 copies; after it the column to copy from, or the character to fill with
from = bus + 8
to = bus + 10
size = bus + 12
cells = bus + 16
columns = 80
rows = 50
backspace = 8
enter = 13

; The disk drive
sector = bus + 128
command = bus + 130
write_name = 2
read_serial = 3
read_sector = 4
write_sector = 5
sector_size = 128

; The I/O expander
inputs = bus
outputs = bus + 2

; The flags of a header, and where they are before the word
hidden = 2
flags = -3

    .org system
    .a16
    .x16
    clc
    xce
    rep #$30
    ldx #data_stack
    txs
    stz !`STATE` + 3
    jmp `COLD`
