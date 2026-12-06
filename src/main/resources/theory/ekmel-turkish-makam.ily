%% This file is part of Ekmelily - Notation of microtonal music with LilyPond.
%% Copyright (C) 2025  Thomas Richter <thomas-richter@aon.at>
%%
%% This program is free software: you can redistribute it and/or modify
%% it under the terms of the GNU General Public License as published by
%% the Free Software Foundation, either version 3 of the License, or
%% (at your option) any later version.
%%
%% This program is distributed in the hope that it will be useful,
%% but WITHOUT ANY WARRANTY; without even the implied warranty of
%% MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
%% GNU General Public License at <http://www.gnu.org/licenses/>
%% for more details.
%%
%%
%% File: ekmel-turkish-makam.ily  -  Include file for Turkish makam (53-EDO)
%% Latest revision: 2025-01-04
%%
%% This file is a variant of "ekmel-53.ily" for Turkish makam,
%% like LilyPond's "turkish-makam.ly" but with SMuFL accidentals.
%%
%% The tables of Turkish makam (keys) and note names are taken from
%% turkish-makam.ly in LilyPond 2.22
%% Copyright (C) 2019--2022 Adam Good <goodadamgood@gmail.com>.
%%
%% NOTE: THIS IS A DRAFT VERSION.
%%

\version "2.19.22"


% Makam alterations (cp. 72-edo and 1/9-tone)
#(define-public KOMA          6/53)  % c   1/12   1/9
#(define-public CEYREK        12/53) %     3/12
#(define-public EKSIK-BAKIYE  18/53) % eb  4/12   3/9
#(define-public BAKIYE        24/53) % b   5/12   4/9
#(define-public KUCUK         30/53) % k   6/12   5/9
#(define-public BUYUKMUCENNEB 48/53) % bm  10/12  8/9
#(define-public TANINI        60/53) % t   11/12  10/9


% Tuning table
ekmTuning = #`(
  (-1     0 54/53 108/53 132/53 186/53 240/53 294/53)
  (#x12 . ,KOMA)
  (#x16 . ,CEYREK)
  (#x20 . ,EKSIK-BAKIYE)
  (#x24 . ,BAKIYE)
  (#x28 . ,KUCUK)
  ;(#x2E . 36/53)
  ;(#x32 . 42/53)
  (#x3C . ,BUYUKMUCENNEB)
  ;(#x40 . 54/53)
  (#x44 . ,TANINI))


% Language tables
ekmLanguages = #'(

;; Makam names
(makam . (
  0
  ()
  (#x12 c)
  (#x13 fc)
  (#x16 i)
  (#x17 fi)
  (#x20 eb)
  (#x21 fu)
  (#x24 b)
  (#x25 fb)
  (#x28 k)
  (#x29 fk)
  (#x3C bm)
  (#x3D fbm)
  (#x44 t)
  (#x45 ft)))
)


% Notation tables
ekmNotations = #'(

;; THM notation
(thm . (
  (#x00 #xE261)
  (#x12 #xE450)
  (#x13 #xE454)
  (#x16 #xE451)
  (#x17 #xE455)
  (#x20 #xE452)
  (#x21 #xE456)
  (#x24 #xE445)
  (#x25 #xE457)
  (#x28 #xE453)
  (#x29 #xE441)
  ;(#x2E)
  ;(#x2F)
  ;(#x32)
  ;(#x33)
  (#x3C)
  (#x3D)
  ;(#x40)
  ;(#x41)
  (#x44)
  (#x45)))
)


\include "ekmel-main.ily"


% Turkish makam (Keys)
makam =
#(define-music-function
  (ls)
  (cheap-list?)
  #{
    \set Staff.keyAlterations = $ls
  #})

bozlak = #`(
  (-1 . ,(- KUCUK))
  (2 . ,(- KUCUK))
)

garip = #`(
  (-1 . ,(- KUCUK))
  (0 . ,BAKIYE)
)

huseyniuc = #`(
  (-1 . ,(- CEYREK))
  (3 . ,EKSIK-BAKIYE)
)

huseynidort = #`(
  (-1 . ,(- CEYREK))
  (3 . ,BAKIYE)
)

kalenderi = #`(
  (-1 . ,(- CEYREK))
  (1 . ,(- KUCUK))
)

kerem = #`(
  (-1 . ,(- CEYREK))
  (2 . ,(- KUCUK))
  (3 . ,BAKIYE)
)

kurdi = #`(
  (-1 . ,(- KUCUK))

)

maya = #`(
  (-1 . ,(- CEYREK))

)

misket = #`(
  (0 . ,BAKIYE)
  (3 . ,BAKIYE)
)


yoruk = #`(
  (-1 . ,(- KUCUK))
  (0 . ,BAKIYE)  
  (3 . ,BAKIYE)
)

% Alteration order for key signatures
\layout {
  \context {
    \Score
    keyAlterationOrder = #`(
      (6 . ,(- KOMA)) (6 . ,(- CEYREK)) (6 . ,(- EKSIK-BAKIYE)) (6 . ,(- BAKIYE)) (6 . ,(- KUCUK)) (6 . ,(- BUYUKMUCENNEB)) (6 . ,(- TANINI))
      (2 . ,(- KOMA)) (2 . ,(- CEYREK)) (2 . ,(- EKSIK-BAKIYE)) (2 . ,(- BAKIYE)) (2 . ,(- KUCUK)) (2 . ,(- BUYUKMUCENNEB)) (2 . ,(- TANINI))
      (5 . ,(- KOMA)) (5 . ,(- CEYREK)) (5 . ,(- EKSIK-BAKIYE)) (5 . ,(- BAKIYE)) (5 . ,(- KUCUK)) (5 . ,(- BUYUKMUCENNEB)) (5 . ,(- TANINI))
      (1 . ,(- KOMA)) (1 . ,(- CEYREK)) (1 . ,(- EKSIK-BAKIYE)) (1 . ,(- BAKIYE)) (1 . ,(- KUCUK)) (1 . ,(- BUYUKMUCENNEB)) (1 . ,(- TANINI))
      (4 . ,(- KOMA)) (4 . ,(- CEYREK)) (4 . ,(- EKSIK-BAKIYE)) (4 . ,(- BAKIYE)) (4 . ,(- KUCUK)) (4 . ,(- BUYUKMUCENNEB)) (4 . ,(- TANINI))
      (0 . ,(- KOMA)) (0 . ,(- CEYREK)) (0 . ,(- EKSIK-BAKIYE)) (0 . ,(- BAKIYE)) (0 . ,(- KUCUK)) (0 . ,(- BUYUKMUCENNEB)) (0 . ,(- TANINI))
      (3 . ,(- KOMA)) (3 . ,(- CEYREK)) (3 . ,(- EKSIK-BAKIYE)) (3 . ,(- BAKIYE)) (3 . ,(- KUCUK)) (3 . ,(- BUYUKMUCENNEB)) (3 . ,(- TANINI))
      (3 . ,KOMA) (3 . ,CEYREK) (3 . ,EKSIK-BAKIYE) (3 . ,BAKIYE) (3 . ,KUCUK) (3 . ,BUYUKMUCENNEB) (3 . ,TANINI)
      (0 . ,KOMA) (0 . ,CEYREK) (0 . ,EKSIK-BAKIYE) (0 . ,BAKIYE) (0 . ,KUCUK) (0 . ,BUYUKMUCENNEB) (0 . ,TANINI)
      (4 . ,KOMA) (4 . ,CEYREK) (4 . ,EKSIK-BAKIYE) (4 . ,BAKIYE) (4 . ,KUCUK) (4 . ,BUYUKMUCENNEB) (4 . ,TANINI)
      (1 . ,KOMA) (1 . ,CEYREK) (1 . ,EKSIK-BAKIYE) (1 . ,BAKIYE) (1 . ,KUCUK) (1 . ,BUYUKMUCENNEB) (1 . ,TANINI)
      (5 . ,KOMA) (5 . ,CEYREK) (5 . ,EKSIK-BAKIYE) (5 . ,BAKIYE) (5 . ,KUCUK) (5 . ,BUYUKMUCENNEB) (5 . ,TANINI)
      (2 . ,KOMA) (2 . ,CEYREK) (2 . ,EKSIK-BAKIYE) (2 . ,BAKIYE) (2 . ,KUCUK) (2 . ,BUYUKMUCENNEB) (2 . ,TANINI)
      (6 . ,KOMA) (6 . ,CEYREK) (6 . ,EKSIK-BAKIYE) (6 . ,BAKIYE) (6 . ,KUCUK) (6 . ,BUYUKMUCENNEB) (6 . ,TANINI)
    )
  }
}
