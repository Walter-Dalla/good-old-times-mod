\ The rest of the system: the monitor, the dictionary, definitions, the line that is typed, the I/O expander and the
\ disk. The order goes on from kernel.fs.

\ --- time and the bus ---

CODE TICK
    wai
    nxt
END-CODE

CODE RBP!
    pla
    mmu #0
    nxt
END-CODE

\ --- the monitor ---

1 VARIABLE TERMADDR

CODE PAGE       \ the cursor stays at column 1, as in the original
    jsr terminal
    lda #1 | ' ' << 8
    ldx #0
    ldy #columns | rows << 8
    jsr rectangle
    lda #1
    sta cursor
    nxt
terminal:               ; from here on the bus shows the monitor; changes A
    lda !`TERMADDR` + 3
    mmu #0
    rts
rectangle:              ; A: the operation and the column or character after it, X: to where, Y: the size
    stx to
    sty size
    sta blit
@wait:
    wai
    lda blit
    and #$FF
    bne @wait
    rts
END-CODE

CODE SCROLL
    jsr scroll
    nxt
scroll:
    jsr terminal
    lda #1 << 8         ; from the second row
    sta from
    lda #3
    ldx #0
    ldy #columns | rows - 1 << 8
    jsr rectangle
    lda #1 | ' ' << 8
    ldx #rows - 1 << 8
    ldy #columns | 1 << 8
    bra rectangle
END-CODE

CODE CR
    jsr newline
    nxt
newline:
    jsr terminal
    lda cursor
    and #$FF00
    clc
    adc #1 << 8
    cmp #rows << 8
    bcc @on
    jsr scroll
    lda #rows - 1 << 8
@on:
    sta cursor
    rts
END-CODE

CODE EMIT
    pla
    jsr emit
    nxt
emit:                   ; the character in A; changes every register
    tay
    jsr terminal
    sep #$20
    .a8
    lda cursor + 1
    sta row
    lda cursor
    tax
    tya
    sta cells,x
    inc cursor
    lda cursor
    cmp #columns
    rep #$20
    .a16
    bcs newline
    rts
END-CODE

CODE BS
    jsr erase
    nxt
erase:
    jsr terminal
    sep #$20
    .a8
    lda cursor
    beq @edge
    dec
    sta cursor
    tax
    lda cursor + 1
    sta row
    lda #' '
    sta cells,x
@edge:
    rep #$20
    .a16
    rts
END-CODE

CODE KEY?
    jsr terminal
    sep #$20
    .a8
    lda key_read
    cmp key_write
    rep #$20
    .a16
    beq @none
    pea #$FFFF
    nxt
@none:
    pea #0
    nxt
END-CODE

CODE KEY
    jsr wait_key
    pha
    nxt
wait_key:               ; gives the character in A
    jsr terminal
    sep #$20
    .a8
@wait:
    lda key_read
    cmp key_write
    bne @typed
    wai
    bra @wait
@typed:
    lda key
    inc key_read
    rep #$20
    .a16
    and #$FF
    rts
END-CODE

CODE AT-XY
    jsr terminal
    pla
    plx
    sep #$20
    .a8
    sta cursor + 1
    txa
    sta cursor
    rep #$20
    .a16
    nxt
END-CODE

: (.") R> DUP TYPE DUP RSTRLEN + >R ;

: SPACE BL EMIT ;

CODE TYPE
    plx
@byte:
    lda 0,x
    and #$FF
    beq @end
    phx
    jsr emit
    plx
    inx
    bra @byte
@end:
    nxt
END-CODE

: . DUP 0< IF '-' EMIT NEGATE THEN U. ;

: U. UITOA TYPE SPACE ;

CODE /MOD
    pla
    sta t0
    lda 0,s
    sea                 ; the sign, as the high half
    jmp floor_divide
END-CODE

\ These two leave each what the other should, as in the original.
: / /MOD DROP ;
: MOD /MOD NIP ;

\ --- the dictionary ---

: ABORT 0SP FALSE STATE ! QUIT ;

line VARIABLE TIBPTR

LATEST VARIABLE VOCAB

end VARIABLE (HERE)

CODE HERE
    lda !`(HERE)` + 3
    pha
    nxt
END-CODE

$1FFF VARIABLE TOP

0 VARIABLE STATE

CODE PROBE      \ the last address before a module that does not keep what is written to it
    ldx #$1FFF
@bank:
    lda 1,x
    eor #$FFFF
    sta 1,x
    cmp 1,x
    bne @end
    eor #$FFFF
    sta 1,x
    txa
    clc
    adc #$2000
    tax
    cpx #$FFFF
    bne @bank
@end:
    phx
    nxt
END-CODE

CODE FREE
    lda !`TOP` + 3
    sec
    sbc !`(HERE)` + 3
    pha
    nxt
END-CODE

: ALLOT
    FREE OVER U> IF HERE SWAP (HERE) +! EXIT THEN
    ." No room left" CR ABORT ;

: , CELL ALLOT ! ;

: ,C 1 ALLOT C! ;

: ,S DUP RSTRLEN ALLOT OVER RSTRLEN MOVE ;

: TIBWORD BL TIBSPLIT ;

: TIBSPLIT TIBPTR @ SWAP SPLIT SWAP TIBPTR ! ;

: HEADER FALSE ,C TIBWORD ,S FALSE ,C VOCAB @ , HERE VOCAB ! ;

HEADLESS : call, 32 ,C , ;                      \ "jsr" to an address

HEADLESS CODE compile                           \ the cell after it goes into the definition
    nxa
    pha
    jmp `,`
END-CODE

: CONSTANT HEADER ' DOCON call, , ;

: CREATE HEADER ' DOVAR call, ;

: VARIABLE CREATE FALSE , ;

\ The other way round from any other Forth, as in the original: [ goes on compiling and ] stops.
CODE [
    lda #1
    sta !`STATE` + 3
    nxt
END-CODE

CODE ]
    stz !`STATE` + 3
    nxt
END-CODE IMMEDIATE

CODE HIDE
    lda #hidden
set_flag:
    ldx !`VOCAB` + 3
    ora !flags & $FFFF,x
put_flags:
    sta !flags & $FFFF,x
    nxt
END-CODE

CODE REVEAL
    ldx !`VOCAB` + 3
    lda #$FFFF - hidden
    and !flags & $FFFF,x
    bra put_flags
END-CODE

CODE IMMEDIATE
    lda #1
    bra set_flag
END-CODE

CODE (does)     \ the word just made calls what comes after this, and the word that made it ends
    tix
    txa
    ldx !`VOCAB` + 3
    sta 1,x
    rli
    nxt
END-CODE

: DOES> compile POSTPONE (does) ' DODOES call, ; IMMEDIATE

: : HEADER HIDE 34 ,C [ ;                       \ 34 = "ent"

: ; compile POSTPONE EXIT REVEAL POSTPONE ] ; IMMEDIATE

: IF compile POSTPONE (?branch) HERE FALSE , ; IMMEDIATE

: THEN HERE SWAP ! ; IMMEDIATE

: ELSE compile POSTPONE (branch) HERE FALSE , SWAP POSTPONE THEN ; IMMEDIATE

: ." compile POSTPONE (.") '"' TIBSPLIT ,S ; IMMEDIATE

CODE BEGIN
    jmp `HERE`
END-CODE IMMEDIATE

: AGAIN compile POSTPONE (branch) , ; IMMEDIATE

: UNTIL compile POSTPONE (?branch) , ; IMMEDIATE

: WHILE POSTPONE IF SWAP ; IMMEDIATE

: REPEAT POSTPONE AGAIN POSTPONE THEN ; IMMEDIATE

HEADLESS 0 VARIABLE loop                         \ the cell after the (do) of the loop being compiled

HEADLESS : do, loop @ HERE loop ! FALSE , HERE ;                \ ( -- the loop around, the start )

HEADLESS : loop, , compile POSTPONE UNLOOP HERE loop @ ! loop ! ;

: DO compile POSTPONE (do) do, ; IMMEDIATE

: ?DO compile POSTPONE (?do) do, ; IMMEDIATE

: LOOP compile POSTPONE (loop) loop, ; IMMEDIATE

: +LOOP compile POSTPONE (+loop) loop, ; IMMEDIATE

: LEAVE compile POSTPONE (leave) loop @ , ; IMMEDIATE

: \ FALSE TIBSPLIT DROP ; IMMEDIATE

: ( ')' TIBSPLIT DROP ; IMMEDIATE

: (") R> DUP RSTRLEN OVER + >R ;

: " compile POSTPONE (") '"' TIBSPLIT ,S ; IMMEDIATE

: TIMES
    STATE @ IF
        compile POSTPONE (lit) FALSE , POSTPONE ?DO POSTPONE ' , POSTPONE LOOP EXIT
    THEN
    POSTPONE ' SWAP FALSE ?DO DUP >R EXECUTE R> LOOP DROP ; IMMEDIATE

: LITERAL compile POSTPONE (lit) POSTPONE ' , ; IMMEDIATE

\ A word that would not run at once is left as a number, its address, as in the original.
: POSTPONE POSTPONE ' DUP 3 - C@ 0= IF compile POSTPONE (lit) THEN , ; IMMEDIATE

: RECURSE VOCAB @ , ; IMMEDIATE

CODE TICKS
    pla
@tick:
    beq @end
    wai
    dec
    bra @tick
@end:
    nxt
END-CODE

CODE SP0
    pea #data_stack
    nxt
END-CODE

CODE RP0
    pea #return_stack
    nxt
END-CODE

CODE >NAME
    plx
    dex
    dex
    dex
    dex                 ; the zero after the name
    sep #$20
    .a8
@byte:
    dex
    lda 0,x
    bne @byte
    inx
    rep #$20
    .a16
    phx
    nxt
END-CODE

: NAME> DUP RSTRLEN + 5 + ;                     \ two bytes past the word, as in the original

CODE FIND       \ from the last character back: most words differ at once
    pla
    sta t0              ; the text,
    tax
    sep #$20
    .a8
@length:
    lda 0,x
    beq @ended
    inx
    bra @length
@ended:
    rep #$20
    .a16
    stx t1              ; and its end
    ldx !`VOCAB` + 3
    beq @none
@word:
    phx
    ldy t1
    dex
    dex
    dex
    dex
    sep #$20
    .a8
@char:
    cpy t0
    beq @whole
    dex
    dey
    lda 0,x
    cmp 0,y
    beq @char
@next:
    rep #$20
    .a16
    plx
    lda !$FFFE,x        ; the word before
    tax
    bne @word
@none:
    phx
    nxt
@whole:
    .a8
    dex
    lda 0,x             ; is it the start of the name too?
    bne @next
    rep #$20
    .a16
    plx
    lda !flags & $FFFF,x
    and #hidden
    bne @hidden
    phx
    nxt
@hidden:
    lda !$FFFE,x
    tax
    bne @word
    bra @none
END-CODE

\ --- the line ---

CODE ACCEPT     \ ( where size -- where ) shows every character and keeps those that fit
    pla
    clc
    adc 0,s
    dec
    sta t1              ; the last place, for the zero
    lda 0,s
    sta t0              ; the place of the next character
@key:
    jsr wait_key
    cmp #enter
    beq @done
    cmp #backspace
    beq @back
    ldx t0
    cpx t1
    bcs @show
    sep #$20
    sta 0,x
    rep #$20
    inx
    stx t0
@show:
    jsr emit
    bra @key
@back:
    lda t0
    cmp 0,s
    beq @key
    dec
    sta t0
    jsr erase
    bra @key
@done:
    ldx t0
    cpx t1
    bcc @end
    bne @full           ; there was no place at all
@end:
    sep #$20
    stz 0,x
    rep #$20
@full:
    nxt
END-CODE

CODE 0SP
    ldx #data_stack
    txs
    nxt
END-CODE

HEADLESS : unknown ( the text -- ) ." No such word: " TYPE CR ABORT ;

: INTERPRET ( text -- )
    TIBPTR ! BEGIN TIBWORD DUP C@ WHILE
        DUP FIND ?DUP IF
            NIP DUP 3 - C@ STATE @ 0= OR IF EXECUTE ELSE , THEN
        ELSE
            DUP C@ ISNUM 0= IF unknown THEN          \ as in the original, 5X is a number too
            ATOI STATE @ IF compile POSTPONE (lit) , THEN
        THEN
    REPEAT DROP ;

: QUIT
    RP0 RP!
    BEGIN
        CR STATE @ IF ." compile: " ELSE ." > " THEN
        TIB line_size ACCEPT SPACE INTERPRET
        DEPTH 0< IF 0SP ." Stack is empty" THEN
    AGAIN ;

: WORDS VOCAB @ BEGIN ?DUP WHILE DUP >NAME TYPE SPACE 2 - @ REPEAT ;

: DEPTH SP@ SP0 SWAP - 2/ ;

: .S SP@ SP0 BEGIN 2DUP U< WHILE 2 - DUP @ . REPEAT 2DROP ;

: ' TIBWORD DUP FIND ?DUP IF NIP EXIT THEN unknown ;

: FORGET
    POSTPONE ' DUP 2 - @ VOCAB ! >NAME 1- (HERE) ! ;

\ --- the I/O expander ---

3 VARIABLE IOXADDR

CODE IOX@
    jsr expander
    lda inputs
    pha
    nxt
expander:
    lda !`IOXADDR` + 3
    mmu #0
    rts
END-CODE

CODE IOX!
    jsr expander
    pla
    sta outputs
    nxt
END-CODE

CODE IOXSET
    jsr expander
    pla
    ora outputs
    sta outputs
    nxt
END-CODE

CODE IOXRST
    jsr expander
    pla
    eor #$FFFF
    and outputs
    sta outputs
    nxt
END-CODE

\ --- the disk ---

2 VARIABLE DISKADDR

HEADLESS CODE drive     \ from here on the bus shows the drive
    lda !`DISKADDR` + 3
    mmu #0
    nxt
END-CODE

HEADLESS CODE ask       \ ( command -- 0 or 255 ) after "drive"
    pla
    sta t0
    sta command
@wait:
    wai
    lda command
    and #$FF
    cmp t0
    beq @wait
    pha
    nxt
END-CODE

: DISKNAME" '"' TIBSPLIT drive bus OVER RSTRLEN MOVE write_name ask DROP ;

\ Takes the 16 digits off the bus first: TYPE turns it to the monitor.
: DISKID drive read_serial ask 0= IF bus SCRATCH 17 MOVE SCRATCH TYPE THEN ;

: DISKWS drive sector ! bus sector_size MOVE write_sector ask DROP ;

: DISKRS drive sector ! read_sector ask DROP bus SWAP sector_size MOVE ;

: SAVE"
    POSTPONE DISKNAME"
    HERE system ?DO I I system - 7 U>> DISKWS sector_size +LOOP ;

0 VARIABLE (blkbuf)

0 VARIABLE (blkno)

0 VARIABLE (blkup)

HEADLESS : each-sector ( DISKRS or DISKWS -- )
    8 FALSE DO
        DUP (blkbuf) @ I 7 << + (blkno) @ 1- 3 << I + ROT EXECUTE
    LOOP DROP FALSE (blkup) ! ;

: FLUSH (blkup) @ IF ' DISKWS each-sector THEN ;

: REVERT ' DISKRS each-sector ;

: BLOCK
    (blkbuf) @ 0= IF 1024 ALLOT (blkbuf) ! THEN
    DUP (blkno) @ = IF DROP ELSE FLUSH (blkno) ! REVERT THEN
    (blkbuf) @ ;

: UPDATE 1 (blkup) ! ;

HEADLESS : current (blkno) @ BLOCK ;

: LIST
    BLOCK CR
    16 FALSE DO
        I 10 < IF SPACE THEN I .
        64 FALSE DO DUP C@ EMIT 1+ LOOP CR
    LOOP DROP ;

: WIPE current 1024 BL FILL UPDATE ;

: PP
    6 << current + DUP 64 BL FILL
    FALSE TIBSPLIT SWAP OVER STRLEN 64 MIN MOVE UPDATE ;

: LOAD
    BLOCK DROP
    16 FALSE DO
        (blkbuf) @ I 6 << + TIB 64 MOVE FALSE TIB 64 + C!
        TIB INTERPRET
    LOOP ;

HEADLESS : greet
    disk_byte C@ DISKADDR ! terminal_byte C@ TERMADDR !
    PROBE TOP ! PAGE CR CR
    ." Good Old Times Forth, " FREE U. ." bytes free" CR QUIT ;

: COLD greet ;
