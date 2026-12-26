\ The oldest words of the system: what a compiled word needs to run, the stack, numbers, memory and texts.
\ The order of the words is that of words.txt, read from its end, so that WORDS shows them as it does there.

\ --- what a definition leaves compiled ---

\ A constant, a variable and a word made with CREATE are "ent" and one of these, with what is theirs after it.
CODE DOCON      \ gives the cell that follows
    nxa
    pha
    rli
    nxt
END-CODE

CODE DOVAR      \ gives the address of what follows
    tix
    phx
    rli
    nxt
END-CODE

CODE DODOES     \ entered by what follows DOES>, itself entered by the word: gives the address after the word, and the
    rla                 ; cells that follow go on
    pha
    nxt
END-CODE

CODE (lit)
    nxa
    pha
    nxt
END-CODE

CODE EXIT
    rli
    nxt
END-CODE

CODE (branch)
    nxa
    tax
    txi
    nxt
END-CODE

CODE (?branch)
    nxa
    ply
    bne @on
    tax
    txi
@on:
    nxt
END-CODE

\ A loop keeps on the return stack its limit and, on top, the index less the limit: it ends when that gets to zero.
\ The cell after (do) and (?do) says where to go on after the loop, past its UNLOOP; that after (leave) is the address
\ of that cell.
CODE (do)
    nxa
    pla
    sec
    sbc 0,s
    plx
    rhx
    rha
    nxt
END-CODE

CODE (?do)
    nxa
    tay
    pla
    sec
    sbc 0,s
    plx
    cmp #0
    beq @over
    rhx
    rha
    nxt
@over:
    tyx
    txi
    nxt
END-CODE

CODE (loop)
    nxa
    tax
    rla
    inc
    rha
    beq @out
    txi
@out:
    nxt
END-CODE

CODE (+loop)    \ ends when it goes past the limit, in the direction of the step
    nxa
    tax
    rla
    clc
    adc 0,s
    rha
    ply
    bmi @down
    bcc @again
    nxt
@down:
    bcc @out
@again:
    txi
@out:
    nxt
END-CODE

CODE (leave)
    rla
    rla
    nxa
    tax
    lda 0,x
    tax
    txi
    nxt
END-CODE

CODE UNLOOP
    rla
    rla
    nxt
END-CODE

CODE I
    lda 0,r
    clc
    adc 2,r
    pha
    nxt
END-CODE

CODE J
    lda 4,r
    clc
    adc 6,r
    pha
    nxt
END-CODE

CODE EXECUTE
    pla
    dec
    pha
    rts
END-CODE

\ --- the stack ---

CODE DUP
    lda 0,s
    pha
    nxt
END-CODE

CODE ?DUP
    lda 0,s
    beq @zero
    pha
@zero:
    nxt
END-CODE

CODE 2DUP
    lda 2,s
    pha
    lda 2,s
    pha
    nxt
END-CODE

CODE DROP
    pla
    nxt
END-CODE

CODE 2DROP
    pla
    pla
    nxt
END-CODE

CODE SWAP
    pla
    plx
    pha
    phx
    nxt
END-CODE

CODE PICK
    pla
    asl
    tsx
    stx t0
    clc
    adc t0
    tax
    lda 0,x
    pha
    nxt
END-CODE

CODE OVER
    lda 2,s
    pha
    nxt
END-CODE

CODE 2OVER      \ copies only the third, as in the original
    lda 4,s
    pha
    nxt
END-CODE

CODE ROT
    pla
    ply
    plx
    phy
    pha
    phx
    nxt
END-CODE

: 2SWAP ROT >R ROT R> ;

CODE -ROT
    pla
    ply
    plx
    pha
    phx
    phy
    nxt
END-CODE

CODE NIP
    pla
    sta 0,s
    nxt
END-CODE

CODE TUCK
    pla
    plx
    pha
    phx
    pha
    nxt
END-CODE

CODE >R
    pla
    rha
    nxt
END-CODE

CODE R>
    rla
    pha
    nxt
END-CODE

\ --- memory ---

CODE !
    plx
    pla
    sta 0,x
    nxt
END-CODE

CODE +!
    plx
    pla
    clc
    adc 0,x
    sta 0,x
    nxt
END-CODE

CODE -!
    plx
    lda 0,x
    sec
    sbc 0,s
    sta 0,x
    pla
    nxt
END-CODE

CODE C!
    plx
    pla
    sep #$20
    sta 0,x
    rep #$20
    nxt
END-CODE

CODE @
    plx
    lda 0,x
    pha
    nxt
END-CODE

CODE C@
    plx
    lda 0,x
    and #$FF
    pha
    nxt
END-CODE

\ --- numbers ---

CODE +
    pla
    clc
    adc 0,s
    sta 0,s
    nxt
END-CODE

CODE -
    lda 2,s
    sec
    sbc 0,s
    sta 2,s
    pla
    nxt
END-CODE

CODE M*
    pla
    tsx
    sec
    mul 0,x
    sta 0,s
    phd
    nxt
END-CODE

CODE UM*
    pla
    tsx
    clc
    mul 0,x
    sta 0,s
    phd
    nxt
END-CODE

CODE *
    pla
    tsx
    mul 0,x
    sta 0,s
    nxt
END-CODE

CODE U*         \ the low half has no sign
    jmp `*`
END-CODE

CODE SM/REM
    pla
    sta t0
    pld
    pla
    sec
    div t0
    phd
    pha
    nxt
END-CODE

CODE FM/MOD     \ rounds toward zero, then down when there is a remainder of the other sign
    pla
    sta t0
    pld
floor_divide:           ; D, the top of the stack and t0
    pla
    sec
    div t0
    tay
    tda
    beq @exact
    eor t0
    bpl @exact
    tda
    clc
    adc t0
    pha
    dey
    phy
    nxt
@exact:
    phd
    phy
    nxt
END-CODE

CODE UM/MOD
    pla
    sta t0
    pld
    pla
    clc
    div t0
    phd
    pha
    nxt
END-CODE

CODE 2*
    pla
    asl
    pha
    nxt
END-CODE

CODE 2/
    lda 0,s
    asl                 ; the sign, to come back at the other end
    pla
    ror
    pha
    nxt
END-CODE

CODE U>>        \ by no places at all it gives 0, as in the original
    plx
    pla
    cpx #0
    bne @bit
    lda #0
@bit:
    lsr
    beq @done           ; also ends a count that is too large
    dex
    bne @bit
@done:
    pha
    nxt
END-CODE

CODE <<
    plx
    pla
@bit:
    cpx #0
    beq @done
    asl
    beq @done
    dex
    bra @bit
@done:
    pha
    nxt
END-CODE

CODE AND
    pla
    and 0,s
    sta 0,s
    nxt
END-CODE

CODE OR
    pla
    ora 0,s
    sta 0,s
    nxt
END-CODE

CODE XOR
    pla
    eor 0,s
    sta 0,s
    nxt
END-CODE

CODE INVERT
    pla
    eor #$FFFF
    pha
    nxt
END-CODE

CODE NEGATE
    pla
    eor #$FFFF
    inc
    pha
    nxt
END-CODE

CODE 1+
    pla
    inc
    pha
    nxt
END-CODE

CODE 1-
    pla
    dec
    pha
    nxt
END-CODE

CODE SP@
    tsx
    phx
    nxt
END-CODE

CODE SP!
    plx
    txs
    nxt
END-CODE

CODE RP@
    trx
    phx
    nxt
END-CODE

CODE RP!
    plx
    txr
    nxt
END-CODE

\ --- comparisons ---

CODE 0=
    pla
    bne no
yes:
    pea #$FFFF
    nxt
no:
    pea #0
    nxt
END-CODE

CODE 0<>
    pla
    bne yes
    bra no
END-CODE

CODE 0<
    pla
    bmi yes
    bra no
END-CODE

CODE <>
    pla
    eor 0,s
    sta 0,s
    bra `0<>`
END-CODE

\ Two numbers with a sign are told apart by the sign of their difference, which is wrong past 32767, as in the original.
: < - 0< ;

CODE >
    pla
    sec
    sbc 0,s
    sta 0,s
    bra `0<`
END-CODE

CODE U<
    pla
    clc
    sbc 0,s
    plx
    bcs yes
    bra no
END-CODE

: U> SWAP U< ;

: <= > 0= ;

: >= < 0= ;

CODE =
    pla
    eor 0,s
    sta 0,s
    jmp `0=`
END-CODE

CODE CELL
    pea #2
    nxt
END-CODE

CODE CELLS
    jmp `2*`
END-CODE

CODE MAX
    lda 2,s
    sec
    sbc 0,s
    bmi keep_top
    pla
    nxt
keep_top:
    pla
    sta 0,s
    nxt
END-CODE

CODE MIN
    lda 2,s
    sec
    sbc 0,s
    bpl keep_top
    pla
    nxt
END-CODE

\ --- memory and texts; a text ends with a zero ---

CODE MOVE       \ from the first byte to the last
    pla
    ply
    clc
    adc 0,s
    sta t0              ; the end of what is copied
    plx
    sep #$20
    .a8
    bra @test
@byte:
    lda 0,x
    sta 0,y
    inx
    iny
@test:
    cpx t0
    bne @byte
    rep #$20
    .a16
    nxt
END-CODE

CODE FILL
    ply
    pla
    clc
    adc 0,s
    sta t0
    plx
    tya
    sep #$20
    .a8
    bra @test
@byte:
    sta 0,x
    inx
@test:
    cpx t0
    bne @byte
    rep #$20
    .a16
    nxt
END-CODE

CODE MEMCMP
    pla
    ply
    clc
    adc 0,s
    sta t0
    plx
    sep #$20
    .a8
    bra @test
@byte:
    lda 0,x
    cmp 0,y
    bne different
    inx
    iny
@test:
    cpx t0
    bne @byte
same:
    rep #$20
    pea #0
    nxt
different:
    rep #$20
    pea #1
    nxt
compare_texts:          ; the texts of STRCMP, at X and Y
    sep #$20
@byte:
    lda 0,x
    cmp 0,y
    bne different
    inx
    iny
    cmp #0
    bne @byte
    bra same
    .a16
END-CODE

CODE STRLEN
    plx
    phx
    sep #$20
    .a8
@byte:
    lda 0,x
    beq @end
    inx
    bra @byte
@end:
    rep #$20
    .a16
    txa
    sec
    sbc 0,s
    sta 0,s
    nxt
END-CODE

CODE RSTRLEN    \ how many characters end at an address: from it back to a zero
    plx
    phx
    sep #$20
    .a8
@byte:
    lda 0,x
    beq @end
    dex
    bra @byte
@end:
    rep #$20
    .a16
    stx t0
    pla
    sec
    sbc t0
    pha
    nxt
END-CODE

HEADLESS : size STRLEN 1+ ;                     \ of a text with its zero

CODE TRUE
    pea #$FFFF
    nxt
END-CODE

CODE FALSE
    pea #0
    nxt
END-CODE

CODE SCRATCH
    pea #scratch
    nxt
END-CODE

CODE TIB
    pea #line
    nxt
END-CODE

10 VARIABLE RADIX

CODE BL
    pea #32
    nxt
END-CODE

CODE UITOA
    pla
    ldx #scratch_end
    stz 0,x
@digit:
    dex
    zea                 ; the high half of what is divided
    clc
    div !`RADIX` + 3
    tay
    tda
    cmp #10
    bcc @plain
    adc #'A' - '0' - 11 ; and the carry
@plain:
    adc #'0'
    sep #$20
    sta 0,x
    rep #$20
    tya
    bne @digit
    phx
    nxt
END-CODE

: WORD BL SPLIT ;

CODE SPLIT
    pla
    plx
    sep #$20
    .a8
    sta t0
@skip:
    lda 0,x
    beq @start
    cmp t0
    bne @start
    inx
    bra @skip
@start:
    txy
@byte:
    lda 0,x
    beq @end
    cmp t0
    beq @cut
    inx
    bra @byte
@cut:
    stz 0,x
    inx
@end:
    rep #$20
    .a16
    phx
    phy
    nxt
END-CODE

CODE STRCMP
    ply
    plx
    jmp compare_texts
END-CODE

CODE ISUNUM
    pla
is_digit:
    jsr digit
    lda #0
    bcs @not
    dec
@not:
    pha
    nxt
digit:                  ; the number that the character in A stands for, with the carry set when it is none
    sec
    sbc #'0'
    cmp #10
    bcc @known
    sbc #'A' - '0' - 10
    cmp #10
    bcc @none
@known:
    cmp !`RADIX` + 3
    rts
@none:
    sec
    rts
END-CODE

CODE ISNUM
    pla
    cmp #'-'
    bne is_digit
    pea #$FFFF
    nxt
END-CODE

CODE UATOI
    plx
    stz t0
@digit:
    lda 0,x
    and #$FF
    jsr digit
    bcs @end
    inx
    sta t1
    lda t0
    mul !`RADIX` + 3
    clc
    adc t1
    sta t0
    bra @digit
@end:
    lda t0
    pha
    nxt
END-CODE

: ATOI DUP C@ '-' = DUP >R - UATOI R> IF NEGATE THEN ;

CODE HEX        \ this one and DECIMAL also run inside a definition, for the numbers in it
    lda #16
    bra set_radix
END-CODE IMMEDIATE

CODE DECIMAL
    lda #10
set_radix:
    sta !`RADIX` + 3
    nxt
END-CODE IMMEDIATE
