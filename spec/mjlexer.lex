package rs.ac.bg.etf.pp1;

import java_cup.runtime.Symbol;

%%
%{
	public static final int EOF = 0;
    // includes line/column position info in the token
	private Symbol new_symbol(int type) {
		return new Symbol(type, yyline+1, yycolumn);
	}

	// ukljucivanje informacije o poziciji tokena
	private Symbol new_symbol(int type, Object value) {
		return new Symbol(type, yyline+1, yycolumn, value);
	}
%}
%cup
%line
%column

%xstate COMMENT

%eofval{
    return new_symbol(sym.EOF);
%eofval}

%%

[ \t\f\b]+        { }
(\r\n|\r|\n)+     { }

"program"		{ return new_symbol(sym.PROGRAM, yytext()); }
"return"		{ return new_symbol(sym.RETURN, yytext()); }
"if"			{ return new_symbol(sym.IF, yytext()); }
"else"			{ return new_symbol(sym.ELSE, yytext()); }
"enum"          { return new_symbol(sym.ENUM, yytext()); }
"print"         { return new_symbol(sym.PRINT, yytext()); }
"read"          { return new_symbol(sym.READ, yytext()); }
"for"           { return new_symbol(sym.FOR, yytext()); }
"break"         { return new_symbol(sym.BREAK, yytext()); }
"continue"      { return new_symbol(sym.CONTINUE, yytext()); }
"switch"        { return new_symbol(sym.SWITCH, yytext()); }
"case"          { return new_symbol(sym.CASE, yytext()); }
"length"        { return new_symbol(sym.LENGTH, yytext()); }
"map"           { return new_symbol(sym.MAP, yytext()); }
"new"           { return new_symbol(sym.NEW, yytext()); }
"void"          { return new_symbol(sym.VOID, yytext()); }
"const"         { return new_symbol(sym.CONST, yytext()); }
"int"           { return new_symbol(sym.INT, yytext()); }
"char"          { return new_symbol(sym.CHAR_T, yytext()); }
"bool"          { return new_symbol(sym.BOOL_T, yytext()); }


"+"			    { return new_symbol(sym.ADD, yytext()); }
"-"			    { return new_symbol(sym.SUB, yytext()); }
"*"			    { return new_symbol(sym.MUL, yytext()); }
"/"			    { return new_symbol(sym.DIV, yytext()); }
"%"			    { return new_symbol(sym.MOD, yytext()); }

"("			    { return new_symbol(sym.LPAREN, yytext()); }
")"			    { return new_symbol(sym.RPAREN, yytext()); }
"["			    { return new_symbol(sym.LBRACKET, yytext()); }
"]"			    { return new_symbol(sym.RBRACKET, yytext()); }
"{"			    { return new_symbol(sym.LBRACE, yytext()); }
"}"			    { return new_symbol(sym.RBRACE, yytext()); }
","			    { return new_symbol(sym.COMMA, yytext()); }
";"			    { return new_symbol(sym.SEMICOLON, yytext()); }
":"             {return new_symbol(sym.COLON, yytext()); }
"."             { return new_symbol(sym.DOT, yytext()); }


"=>"            { return new_symbol(sym.ARROW, yytext()); }
"="			    { return new_symbol(sym.ASSIGN, yytext()); }
"++"            { return new_symbol(sym.INC, yytext()); }
"--"            { return new_symbol(sym.DEC, yytext()); }
"!"             {return new_symbol(sym.NOT, yytext()); }
"&&"            {return new_symbol(sym.AND, yytext()); }
"||"            {return new_symbol(sym.OR, yytext()); }
"=="            {return new_symbol(sym.EQ, yytext()); }
"!="            {return new_symbol(sym.NEQ, yytext()); }
"<"             {return new_symbol(sym.LT, yytext()); }
"<="            {return new_symbol(sym.LEQ, yytext()); }
">"             {return new_symbol(sym.GT, yytext()); }
">="            {return new_symbol(sym.GEQ, yytext()); }
"?"             {return new_symbol(sym.QUESTION, yytext()); }

"//"                      { yybegin(COMMENT); }
<COMMENT> [^\r\n]*         { /* pojedi sve do kraja linije */ }
<COMMENT> (\r\n|\r|\n)+    { yybegin(YYINITIAL); }

[0-9]+			                { return new_symbol (sym.NUMBER, new Integer (yytext())); }
"'"."'"			                { return new_symbol (sym.CHAR, new Character (yytext().charAt(1))); }
("true"|"false")			    { return new_symbol (sym.BOOLEAN, yytext().equals("true")? 1 : 0); }
([a-z]|[A-Z])[a-z|A-Z|0-9|_]* 	{ return new_symbol (sym.IDENT, yytext()); }

.                               { System.err.println("Leksicka greska ("+yytext()+") u liniji "+(yyline+1)); }

