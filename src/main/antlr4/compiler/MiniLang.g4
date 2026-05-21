grammar MiniLang;

// ==================== Parser Rules ====================

program
    : (declaration | statement)* EOF
    ;

declaration
    : varDecl
    | funcDecl
    ;

varDecl
    : type ID (ASSIGN expr)? SEMI
    ;

funcDecl
    : FUNC ID LPAREN paramList? RPAREN COLON returnType block
    ;

paramList
    : param (COMMA param)*
    ;

param
    : type ID
    ;

returnType
    : type
    | VOID_TYPE
    ;

type
    : INT_TYPE
    | FLOAT_TYPE
    | STRING_TYPE
    | BOOL_TYPE
    ;

block
    : LBRACE (declaration | statement)* RBRACE
    ;

statement
    : assignment
    | ifStatement
    | whileStatement
    | returnStatement
    | printStatement
    | exprStatement
    | block
    ;

assignment
    : ID ASSIGN expr SEMI
    ;

ifStatement
    : IF LPAREN expr RPAREN block (ELSE block)?
    ;

whileStatement
    : WHILE LPAREN expr RPAREN block
    ;

returnStatement
    : RETURN expr? SEMI
    ;

printStatement
    : PRINT LPAREN expr RPAREN SEMI
    ;

exprStatement
    : expr SEMI
    ;

expr
    : LPAREN expr RPAREN                          # ParenExpr
    | (NOT | MINUS) expr                           # UnaryExpr
    | expr op=(STAR | SLASH | PERCENT) expr        # MulDivExpr
    | expr op=(PLUS | MINUS) expr                  # AddSubExpr
    | expr op=(LT | GT | LEQ | GEQ) expr           # RelExpr
    | expr op=(EQ | NEQ) expr                      # EqExpr
    | expr AND expr                                # AndExpr
    | expr OR expr                                 # OrExpr
    | ID LPAREN argList? RPAREN                    # FuncCallExpr
    | ID                                           # IdentExpr
    | INT_LITERAL                                  # IntLitExpr
    | FLOAT_LITERAL                                # FloatLitExpr
    | STRING_LITERAL                               # StringLitExpr
    | (TRUE | FALSE)                               # BoolLitExpr
    ;

argList
    : expr (COMMA expr)*
    ;

// ==================== Lexer Rules ====================

// Keywords (must come before ID)
INT_TYPE    : 'int' ;
FLOAT_TYPE  : 'float' ;
STRING_TYPE : 'string' ;
BOOL_TYPE   : 'bool' ;
VOID_TYPE   : 'void' ;
IF          : 'if' ;
ELSE        : 'else' ;
WHILE       : 'while' ;
FUNC        : 'func' ;
RETURN      : 'return' ;
PRINT       : 'print' ;
TRUE        : 'true' ;
FALSE       : 'false' ;

// Multi-char operators (must come before single-char)
EQ          : '==' ;
NEQ         : '!=' ;
LEQ         : '<=' ;
GEQ         : '>=' ;
AND         : '&&' ;
OR          : '||' ;

// Single-char operators
PLUS        : '+' ;
MINUS       : '-' ;
STAR        : '*' ;
SLASH       : '/' ;
PERCENT     : '%' ;
ASSIGN      : '=' ;
LT          : '<' ;
GT          : '>' ;
NOT         : '!' ;

// Delimiters
LPAREN      : '(' ;
RPAREN      : ')' ;
LBRACE      : '{' ;
RBRACE      : '}' ;
SEMI        : ';' ;
COMMA       : ',' ;
COLON       : ':' ;

// Literals (FLOAT before INT so 3.14 matches FLOAT not INT.INT)
FLOAT_LITERAL  : [0-9]+ '.' [0-9]+ ;
INT_LITERAL    : [0-9]+ ;
STRING_LITERAL : '"' (~["\r\n])* '"' ;

// Identifiers
ID : [a-zA-Z_][a-zA-Z0-9_]* ;

// Skip whitespace and comments
WS            : [ \t\r\n]+ -> skip ;
LINE_COMMENT  : '//' ~[\r\n]* -> skip ;
BLOCK_COMMENT : '/*' .*? '*/' -> skip ;
