grammar SimpleLang;

prog : dec+ EOF;

dec
    : type Idfr LParen vardec? RParen body  #FunctionDec
;

vardec
    : typed_idfr (Comma typed_idfr)*     #VarDecList
;

typed_idfr
    : type Idfr
;

type
    : IntType | BoolType | UnitType
;

body
    : LBrace ( typed_idfr Assign exp Semicolon)* ene RBrace #BodyExpr
;

block
    : LBrace ene RBrace    #BlockRule
;

ene
    : exp (Semicolon exp)*  #ExprSeq
;

exp
    : Idfr Assign exp                                       #AssignExpr
    | LParen exp binop exp RParen                           #BinOpExpr
    | unop exp                                              #UnOpExpr
    | Idfr LParen args? RParen                              #InvokeExpr
    | block                                                 #BlockExpr
    | If exp Then block Else block                          #IfExpr
    | While exp Do block                                    #WhileExpr
    | Repeat block Until exp                                #RepeatExpr
    | Print exp                                             #PrintExpr
    | Space                                                 #SpaceExpr
    | NewLine                                               #NewLineExpr
    | Skip                                                  #SkipExpr
    | Idfr                                                  #IdExpr
    | IntLit                                                #IntExpr
    | BoolLit                                               #BoolExpr
;

args
    : exp (Comma exp)*     #ArgsList
;

unop
    : Minus     #NegUnop
    | Not       #NotUnop
;


binop
    : EqEq       #EqEqBinop
    | Less       #LessBinop
    | Greater    #GreaterBinop
    | LessEq     #LessEqBinop
    | GreaterEq  #GreaterEqBinop
    | Plus       #PlusBinop
    | Minus      #MinusBinop
    | Times      #TimesBinop
    | Div        #DivBinop
    | And        #AndBinop
    | Or         #OrBinop
    | Xor        #XorBinop
;


LParen : '(' ;
Comma : ',' ;
RParen : ')' ;
LBrace : '{' ;
Semicolon : ';' ;
RBrace : '}' ;

EqEq : '==' ;
Less : '<' ;
LessEq : '<=' ;
Greater   : '>';
GreaterEq : '>=';

Plus : '+' ;
Times : '*' ;
Minus : '-' ;

Div       : '/';
And       : '&';
Or        : '|';
Xor       : '^';
Not       : '~';

Assign : ':=' ;

Print : 'print' ;
Space : 'space' ;
NewLine : 'newline' ;
If : 'if' ;
Then : 'then' ;
Else : 'else' ;
While   : 'while';
Do      : 'do';
Repeat  : 'repeat';
Until   : 'until';
Skip    : 'skip';

IntType : 'int' ;
BoolType : 'bool' ;
UnitType : 'unit' ;

BoolLit : 'true' | 'false' ;
IntLit : '0' | ([1-9][0-9]*) ;
Idfr : [a-z][A-Za-z0-9_]* ;
WS : [ \n\r\t]+ -> skip ;