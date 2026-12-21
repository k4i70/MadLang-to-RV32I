grammar MadLang;

// ─── Parser Rules ─────────────────────────────────────────────────────────────

program
    : declaration* EOF
    ;

declaration
    : funcDecl
    | varDecl
    | statement
    ;

// fn name(params): returnType { body }
funcDecl
    : FN IDENT LPAREN paramList? RPAREN COLON varType LBRACE declaration* RBRACE
    ;

paramList
    : param (COMMA param)*
    ;

param
    : IDENT COLON varType
    ;

// name: type [= expr];
varDecl
    : IDENT COLON varType (ASSIGN expr)? SEMICOLON
    ;

varType
    : INT_TYPE
    | BOOL_TYPE
    ;

statement
    : LBRACE declaration* RBRACE                                   # blockStmt
    | IF LPAREN expr RPAREN statement (ELSE statement)?            # ifStmt
    | WHILE LPAREN expr RPAREN statement                           # whileStmt
    | RETURN expr SEMICOLON                                        # returnStmt
    | IDENT ASSIGN expr SEMICOLON                                  # assignStmt
    | expr SEMICOLON                                               # exprStmt
    ;

// ─── Expressions (precedence low → high) ─────────────────────────────────────

expr
    : expr OR andExpr    # orExpr
    | andExpr            # passAndExpr
    ;

andExpr
    : andExpr AND eqExpr  # andExprRule
    | eqExpr              # passEqExpr
    ;

eqExpr
    : eqExpr (EQ | NEQ) relExpr  # eqExprRule
    | relExpr                     # passRelExpr
    ;

relExpr
    : relExpr (LT | LE | GT | GE) addExpr  # relExprRule
    | addExpr                               # passAddExpr
    ;

addExpr
    : addExpr (PLUS | MINUS) mulExpr  # addExprRule
    | mulExpr                          # passMulExpr
    ;

mulExpr
    : mulExpr (STAR | SLASH | PERCENT) unaryExpr  # mulExprRule
    | unaryExpr                                    # passUnaryExpr
    ;

unaryExpr
    : BANG unaryExpr    # notExpr
    | MINUS unaryExpr   # negExpr
    | primary           # passPrimary
    ;

primary
    : INTEGER_LIT                              # intLit
    | TRUE                                     # trueLit
    | FALSE                                    # falseLit
    | OUTPUT LPAREN expr RPAREN               # outputExpr
    | INPUT LPAREN RPAREN                     # inputExpr
    | IDENT LPAREN argList? RPAREN            # callExpr
    | IDENT                                    # varExpr
    | LPAREN expr RPAREN                       # groupExpr
    ;

argList
    : expr (COMMA expr)*
    ;

// ─── Lexer Rules ──────────────────────────────────────────────────────────────

// Keywords must come before IDENT so they are matched first
FN          : 'fn' ;
IF          : 'if' ;
ELSE        : 'else' ;
WHILE       : 'while' ;
RETURN      : 'return' ;
TRUE        : 'true' ;
FALSE       : 'false' ;
INT_TYPE    : 'int' ;
BOOL_TYPE   : 'bool' ;
OUTPUT      : 'output' ;
INPUT       : 'input' ;

// Multi-char operators before single-char variants
AND         : '&&' ;
OR          : '||' ;
EQ          : '==' ;
NEQ         : '!=' ;
LE          : '<=' ;
GE          : '>=' ;
LT          : '<' ;
GT          : '>' ;
BANG        : '!' ;
PLUS        : '+' ;
MINUS       : '-' ;
STAR        : '*' ;
SLASH       : '/' ;
PERCENT     : '%' ;
ASSIGN      : '=' ;

LPAREN      : '(' ;
RPAREN      : ')' ;
LBRACE      : '{' ;
RBRACE      : '}' ;
SEMICOLON   : ';' ;
COLON       : ':' ;
COMMA       : ',' ;

INTEGER_LIT : [0-9]+ ;
IDENT       : [a-zA-Z_][a-zA-Z_0-9]* ;

LINE_COMMENT  : '//' ~[\r\n]* -> skip ;
BLOCK_COMMENT : '/*' .*? '*/' -> skip ;
WS            : [ \t\r\n]+    -> skip ;
