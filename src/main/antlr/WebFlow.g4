grammar WebFlow;

program
    : startDecl? roleDecl* pageDecl+ controllerDecl+ EOF
    ;

startDecl
    : START ID
    ;

roleDecl
    : ROLE ID LBRACE ALLOW idList SEMI RBRACE
    ;

pageDecl
    : PAGE ID extendsClause? rolesClause? headerClause? LBRACE bodyItem* RBRACE
    ;

extendsClause
    : EXTENDS idList
    ;

rolesClause
    : ROLES idList
    ;

headerClause
    : HEADER STRING
    ;

idList
    : ID (COMMA ID)*
    ;

bodyItem
    : inItem
    | outItem
    | linkItem
    | logoutItem
    | dataItem
    ;

inItem
    : IN COLON inputWidget SEMI
    ;

outItem
    : OUT COLON outputWidget SEMI
    ;

linkItem
    : LINK COLON ID LPAREN STRING RPAREN SEMI
    ;

// logout: page("label");  a link that ends the session (role and values), then opens the page
logoutItem
    : LOGOUT COLON ID LPAREN STRING RPAREN SEMI
    ;

dataItem
    : DATA ID (ASSIGN literal)? SEMI
    ;

inputWidget
    : FIELD LPAREN ID RPAREN
    | PASSWORD LPAREN ID RPAREN
    | TEXTAREA LPAREN ID RPAREN
    | CHECKBOX LPAREN ID RPAREN
    | RADIO LPAREN ID COMMA stringList RPAREN
    | SELECT LPAREN ID COMMA stringList RPAREN
    ;

outputWidget
    : TEXT LPAREN (STRING | ID) RPAREN
    | HEADING LPAREN STRING RPAREN
    | IMAGE LPAREN STRING RPAREN
    ;

stringList
    : STRING (COMMA STRING)*
    ;

controllerDecl
    : CONTROLLER ID CONTROLS ID LBRACE stmt* RBRACE
    ;

stmt
    : ifStmt
    | goStmt
    | setStmt
    | showStmt
    ;

// if body can be a block {...} or one statement, like the assignment example:
//   if (valid(name, pass)) go p2;
// a dangling else belongs to the nearest if (ANTLR picks the first alternative)
ifStmt
    : IF LPAREN expr RPAREN block (ELSE block)?
    ;

block
    : LBRACE stmt* RBRACE
    | stmt
    ;

goStmt
    : GO ID SEMI
    ;

setStmt
    : SET ident ASSIGN expr SEMI
    ;

showStmt
    : SHOW STRING SEMI
    ;

expr
    : orExpr
    ;

orExpr
    : andExpr (OR andExpr)*
    ;

andExpr
    : notExpr (AND notExpr)*
    ;

notExpr
    : NOT notExpr
    | compareExpr
    ;

compareExpr
    : addExpr ((EQ | NEQ | LT | GT | LE | GE) addExpr)?
    ;

addExpr
    : mulExpr ((PLUS | MINUS) mulExpr)*
    ;

mulExpr
    : unaryExpr ((STAR | SLASH) unaryExpr)*
    ;

unaryExpr
    : MINUS unaryExpr
    | primary
    ;

primary
    : literal
    | ident LPAREN argList? RPAREN
    | ident
    | LPAREN expr RPAREN
    ;

ident
    : ID
    | ROLE
    ;

argList
    : expr (COMMA expr)*
    ;

literal
    : STRING
    | INT
    | TRUE
    | FALSE
    ;

START      : S T A R T ;
PAGE       : P A G E ;
EXTENDS    : E X T E N D S ;
HEADER     : H E A D E R ;
IN         : I N ;
OUT        : O U T ;
LINK       : L I N K ;
LOGOUT     : L O G O U T ;
DATA       : D A T A ;
FIELD      : F I E L D ;
PASSWORD   : P A S S W O R D ;
TEXTAREA   : T E X T A R E A ;
CHECKBOX   : C H E C K B O X ;
RADIO      : R A D I O ;
SELECT     : S E L E C T ;
TEXT       : T E X T ;
HEADING    : H E A D I N G ;
IMAGE      : I M A G E ;
CONTROLLER : C O N T R O L L E R ;
CONTROLS   : C O N T R O L S ;
IF         : I F ;
ELSE       : E L S E ;
GO         : G O ;
SET        : S E T ;
SHOW       : S H O W ;
ROLE       : R O L E ;
ROLES      : R O L E S ;
ALLOW      : A L L O W ;
AND        : A N D ;
OR         : O R ;
NOT        : N O T ;
TRUE       : T R U E ;
FALSE      : F A L S E ;

LPAREN : '(' ;
RPAREN : ')' ;
LBRACE : '{' ;
RBRACE : '}' ;
COMMA  : ',' ;
SEMI   : ';' ;
COLON  : ':' ;
ASSIGN : '=' ;
EQ     : '==' ;
NEQ    : '!=' ;
LE     : '<=' ;
GE     : '>=' ;
LT     : '<' ;
GT     : '>' ;
PLUS   : '+' ;
MINUS  : '-' ;
STAR   : '*' ;
SLASH  : '/' ;

ID     : [a-zA-Z_] [a-zA-Z0-9_]* ;
INT    : [0-9]+ ;
STRING : '"' ( '\\' . | ~["\\\r\n] )* '"' ;

LINE_COMMENT  : '//' ~[\r\n]* -> skip ;
BLOCK_COMMENT : '/*' .*? '*/' -> skip ;
WS            : [ \t\r\n]+ -> skip ;

fragment A : [aA] ;
fragment B : [bB] ;
fragment C : [cC] ;
fragment D : [dD] ;
fragment E : [eE] ;
fragment F : [fF] ;
fragment G : [gG] ;
fragment H : [hH] ;
fragment I : [iI] ;
fragment K : [kK] ;
fragment L : [lL] ;
fragment M : [mM] ;
fragment N : [nN] ;
fragment O : [oO] ;
fragment P : [pP] ;
fragment R : [rR] ;
fragment S : [sS] ;
fragment T : [tT] ;
fragment U : [uU] ;
fragment V : [vV] ;
fragment W : [wW] ;
fragment X : [xX] ;
