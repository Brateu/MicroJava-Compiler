package rs.ac.bg.etf.pp1;

import org.apache.log4j.Logger;
import rs.ac.bg.etf.pp1.ast.*;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.Obj;
import rs.etf.pp1.symboltable.concepts.Struct;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.HashSet;

public class SemAnalyzer extends VisitorAdaptor {

    private boolean errorDetected = false;
    int nVars;
    private Obj currentProg;
    private Obj currentMethod;
    private Struct currentType;
    private Integer constant;
    private Struct constantType;
    private final Struct booleanType = Tab.find("boolean").getType();
    private Obj mainMethod;

    private Obj currentEnumTypeObj = null;   // Obj.Type za enum (npr. Broj)
    private String currentEnumName = null;
    private int enumNextValue = 0;
    private Integer enumAssignedValue = null;
    private final Set<Integer> enumUsedValues = new HashSet<>();
    private boolean enumScopeOpened = false;

    private boolean returnHappened;
    private boolean returnWithValue;

    private int loopCnt = 0;
    private int switchDepth = 0;
    private HashSet<Integer> caseLabels = null;

    private Obj callTarget = null;             // metoda koju pozivamo
    private ArrayList<Struct> actArgTypes = null; // tipovi stvarnih argumenata, redom

    private Obj pendingCallTarget = null;      // meta poziva (metoda)
    private ArrayList<Struct> pendingArgs = null; // argumenti za taj poziv

    private static class CallFrame {
        Obj target;                 // metoda koja se poziva
        ArrayList<Struct> args = new ArrayList<>(); // tipovi argumenata
        CallFrame() {}
    }
    private java.util.Deque<CallFrame> callStack = new java.util.ArrayDeque<>();



    Logger log = Logger.getLogger(getClass());

    public void report_error(String message, SyntaxNode info) {
        errorDetected = true;
        StringBuilder msg = new StringBuilder(message);
        int line = (info == null) ? 0: info.getLine();
        if (line != 0)
            msg.append (" na liniji ").append(line);
        log.error(msg.toString());
    }

    public void report_info(String message, SyntaxNode info) {
        StringBuilder msg = new StringBuilder(message);
        int line = (info == null) ? 0: info.getLine();
        if (line != 0)
            msg.append (" na liniji ").append(line);
        log.info(msg.toString());
    }

    public boolean passed() {
        return !errorDetected;
    }

    //HELPER

    private boolean checkStandardCall(Obj target, ArrayList<Struct> args, SyntaxNode where) {
        if (target == null || target == Tab.noObj) return false;

        String name = target.getName();
        int got = (args == null) ? 0 : args.size();

        if ("chr".equals(name)) {
            if (got != 1) {
                report_error("chr ocekuje tacno 1 argument", where);
                return true;
            }
            Struct a0 = args.get(0);
            if (!equiv(a0, Tab.intType)) {
                report_error("chr(e): e mora biti tipa int (dobijeno " + typeToString(a0) + ")", where);
            }
            return true;
        }

        if ("ord".equals(name)) {
            if (got != 1) {
                report_error("ord ocekuje tacno 1 argument", where);
                return true;
            }
            Struct a0 = args.get(0);
            if (!equiv(a0, Tab.charType)) {
                report_error("ord(c): c mora biti tipa char (dobijeno " + typeToString(a0) + ")", where);
            }
            return true;
        }

        if ("len".equals(name)) {
            if (got != 1) {
                report_error("len ocekuje tacno 1 argument", where);
                return true;
            }
            Struct a0 = args.get(0);
            if (a0 == null || a0 == Tab.noType) return true; // vec imas gresku gore
            if (a0.getKind() != Struct.Array) {
                report_error("len(a): a mora biti niz (dobijeno " + typeToString(a0) + ")", where);
            }
            return true;
        }

        return false;
    }

    private boolean equiv(Struct a, Struct b) {
        if (a == null || b == null) return false;
        if (a == Tab.noType || b == Tab.noType) return false;

        if (a.getKind() == Struct.Array && b.getKind() == Struct.Array) {
            return equiv(a.getElemType(), b.getElemType());
        }
        return a.equals(b); // ili a == b ako hoćeš strože
    }

    //PROGRAM
    @Override
    public void visit(ProgramName programName) {
        currentProg = Tab.insert(Obj.Prog, programName.getI1(), Tab.noType);
        Tab.openScope();
    }

    @Override
    public void visit(Program program) {
        this.nVars =  Tab.currentScope().getnVars();
        Tab.chainLocalSymbols(currentProg);
        Tab.closeScope();
        currentProg = null;
        if(mainMethod == null || mainMethod.getLevel() > 0){
            report_error("Metoda 'main' nije definisana", program);
        }
    }

    //CONSTANTS
    @Override
    public void visit(ConstDecl constDecl) {
        Obj con = Tab.currentScope().findSymbol(constDecl.getI2());

        if (con == null || con == Tab.noObj) {
            if (constantType == null) {
                report_error("Interna greska: nema tipa konstante", constDecl);
                return;
            }
            if (constantType.assignableTo(currentType)) {
                con = Tab.insert(Obj.Con, constDecl.getI2(), currentType);
                if (con != null) con.setAdr(constant);
            } else {
                report_error("Tipovi nisu kompatibilni", constDecl);
            }
        } else {
            report_error("Konstanta '" + constDecl.getI2() + "' vec postoji", constDecl);
        }
    }

    @Override
    public void visit(Constant_num constantNum){
        constant = constantNum.getN1();
        constantType = Tab.intType;
    }

    @Override
    public void visit(Constant_char constantChar){
        constant = Integer.valueOf(constantChar.getC1());
        constantType = Tab.charType;
    }

    @Override
    public void visit(Constant_bool constantBool){
        constant = constantBool.getB1();
        constantType = booleanType;
    }

    @Override
    public void visit(ConstInitMore_comma constInitMore) {
        String name = constInitMore.getI1();
        Obj con = Tab.currentScope().findSymbol(name);
        if (con == null || con == Tab.noObj) {
            if (constantType == null) {
                report_error("Interna greska: nema tipa konstante", constInitMore);
                return;
            }
            if (constantType.assignableTo(currentType)) {
                con = Tab.insert(Obj.Con, name, currentType);
                if (con != null) con.setAdr(constant);
            } else {
                report_error("Tipovi nisu kompatibilni za konstantu '" + name + "'", constInitMore);
            }
        }
        else{
            report_error("Konstanta '" + name + "' vec postoji", constInitMore);
        }
    }

    //TYPES
    @Override
    public void visit(Type_bool typeBool){
        Obj typeBoolObj = Tab.find("boolean");
        if (typeBoolObj == Tab.noObj) {
            report_error("Ne postojeci tip'", typeBool);
            currentType = Tab.noType;
        }
        else if(typeBoolObj.getKind() != Obj.Type) {
            report_error("Tip '" + typeBool + "' nije tip", typeBool);
            currentType = Tab.noType;
        }
        else{
            currentType = typeBoolObj.getType();
        }
    }

    @Override
    public void visit(Type_int typeInt){
        Obj typeIntObj = Tab.find("int");
        if (typeIntObj == Tab.noObj) {
            report_error("Ne postojeci tip'", typeInt);
            currentType = Tab.noType;
        }
        else if(typeIntObj.getKind() != Obj.Type) {
            report_error("Tip '" + typeInt + "' nije tip", typeInt);
            currentType = Tab.noType;
        }
        else{
            currentType = typeIntObj.getType();
        }
    }

    @Override
    public void visit(Type_char typeChar){
        Obj typeCharObj = Tab.find("char");
        if (typeCharObj == Tab.noObj) {
            report_error("Ne postojeci tip'", typeChar);
            currentType = Tab.noType;
        }
        else if(typeCharObj.getKind() != Obj.Type) {
            report_error("Tip '" + typeChar + "' nije tip", typeChar);
            currentType = Tab.noType;
        }
        else{
            currentType = typeCharObj.getType();
        }
    }

    @Override
    public void visit(Type_ident typeIdent){
        Obj typeIdentObj = Tab.find(typeIdent.getI1());
        if (typeIdentObj == Tab.noObj) {
            report_error("Ne postojeci tip'", typeIdent);
            currentType = Tab.noType;
        }
        else if(typeIdentObj.getKind() != Obj.Type) {
            report_error("Tip '" + typeIdent + "' nije tip", typeIdent);
            currentType = Tab.noType;
        }
        else{
            currentType = typeIdentObj.getType();
        }
    }

    //VARIABLES
    @Override
    public void visit(VarItem_var varItem_var) {
        if(currentType == null) currentType = Tab.noType;
        Obj var = Tab.currentScope().findSymbol(varItem_var.getI1());
        if (var == null || var == Tab.noObj) {

            var = Tab.insert(Obj.Var, varItem_var.getI1(), currentType);
        } else {
            report_error("Varijabla '" + varItem_var.getI1() + "' vec postoji", varItem_var);
        }
    }

    @Override
    public void visit(VarItem_arr varItem_arr) {
        Obj var = Tab.currentScope().findSymbol(varItem_arr.getI1());
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, varItem_arr.getI1(), new Struct(Struct.Array, currentType));
        } else {
            report_error("Varijabla '" + varItem_arr.getI1() + "' vec postoji", varItem_arr);

        }
    }

    @Override
    public void visit(LocalType_int n) {
        currentType = Tab.intType;
    }

    @Override
    public void visit(LocalType_char n) {
        currentType = Tab.charType;
    }

    @Override
    public void visit(LocalType_bool n) {
        currentType = booleanType;
    }
    @Override
    public void visit(LocalVarDecl n) {
        // ništa specijalno, ali dobro mesto da validiraš currentType != null
        if (currentType == null) currentType = Tab.noType;
    }
    //METHODS

    @Override
    public void visit(MethodDecl methodDecl) {

        if (currentMethod != null && "main".equals(currentMethod.getName())) {
            if (currentMethod.getType() != Tab.noType) {
                report_error("Metoda 'main' mora biti deklarisana kao void", methodDecl);
            }
            if (currentMethod.getLevel() != 0) {
                report_error("Metoda 'main' mora biti bez argumenata", methodDecl);
            }
        }
        if (currentMethod != null && currentMethod.getType() != Tab.noType && !returnHappened) {
            report_error("Metoda '" + currentMethod.getName() + "' mora imati return sa povratnom vrednosti", methodDecl);
        }

        if (currentMethod == null) {
            report_error("Interna greska: currentMethod je null u MethodDecl", methodDecl);
            Tab.closeScope();
            return;
        }
        Tab.chainLocalSymbols(currentMethod);
        Tab.closeScope();

        currentMethod = null;
        returnHappened = false;
        returnWithValue = false;
    }

    @Override
    public void visit(MethRetAndName_void methRetAndName_void) {
        returnHappened = false;
        returnWithValue = false;
        currentMethod = Tab.insert(Obj.Meth, methRetAndName_void.getI1(), Tab.noType);
        Tab.openScope();
        if(methRetAndName_void.getI1().equalsIgnoreCase("main")){
            mainMethod = currentMethod;
        }
    }

    @Override
    public void visit(MethRetAndName_type methRetAndName_type) {
        returnHappened = false;
        returnWithValue = false;
        currentMethod = Tab.insert(Obj.Meth, methRetAndName_type.getI2(), currentType);
        Tab.openScope();


    }

    private String typeToString(Struct t) {
        if (t == null || t == Tab.noType) return "notype";
        if (t == Tab.intType) return "int";
        if (t == Tab.charType) return "char";
        if (t == booleanType) return "boolean";

        if (t.getKind() == Struct.Array) {
            return typeToString(t.getElemType()) + "[]";
        }

        if (t.getKind() == Struct.Enum) {
            // enum ime ne stoji direktno u Struct-u, nego u Obj.Type u tabeli simbola
            // pa ga nađemo tako što prođemo kroz globalni scope
            for (Obj o : Tab.currentScope().values()) { // ako values() postoji kod tebe
                if (o.getKind() == Obj.Type && o.getType() == t) return o.getName();
            }
            return "enum";
        }

        return "type(kind=" + t.getKind() + ")";
    }



    //FORMAL PARAMETERS

    @Override
    public void visit(FormPar_var formPar_var) {
        Obj var = null;

        if(currentMethod == null){
            report_error("Interna greska: nema metode", formPar_var);
        }else {
            var = Tab.currentScope().findSymbol(formPar_var.getI2());
        }
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, formPar_var.getI2(), currentType);
            int fp = currentMethod.getLevel() + 1;
            var.setFpPos(fp);
            currentMethod.setLevel(fp);
        } else {
            report_error("Formalni parametar '" + formPar_var.getI2() + "' vec postoji", formPar_var);

        }
    }

    @Override
    public void visit(FormPar_arr formPar_arr) {
        Obj var = null;

        if(currentMethod == null){
            report_error("Interna greska: nema metode", formPar_arr);
        }else {
            var = Tab.currentScope().findSymbol(formPar_arr.getI2());
        }
        if (var == null || var == Tab.noObj) {
            var = Tab.insert(Obj.Var, formPar_arr.getI2(), new Struct(Struct.Array, currentType));
            int fp = currentMethod.getLevel() + 1;
            var.setFpPos(fp);
            currentMethod.setLevel(fp);
        } else {
            report_error("Formalni parametar '" + formPar_arr.getI2() + "' vec postoji", formPar_arr);

        }
    }

    //ENUMS

    @Override
    public void visit(EnumName en) {
        currentEnumName = en.getI1();

        // Provera da li enum tip vec postoji u trenutnom scope-u (program scope)
        Obj exists = Tab.currentScope().findSymbol(currentEnumName);
        if (exists != null && exists != Tab.noObj) {
            report_error("Enum '" + currentEnumName + "' vec postoji", en);
            currentEnumName = null;
            currentEnumTypeObj = null;
            enumScopeOpened = false;
            return;
        }

        // Ubaci enum kao tip
        Struct enumStruct = new Struct(Struct.Enum);
        currentEnumTypeObj = Tab.insert(Obj.Type, currentEnumName, enumStruct);

        // Otvori scope samo za konstante ovog enum-a
        Tab.openScope();
        enumScopeOpened = true;

        // Reset stanja za vrednosti
        enumNextValue = 0;
        enumAssignedValue = null;
        enumUsedValues.clear();
    }

    @Override
    public void visit(EnumAssignOpt_val opt) {
        enumAssignedValue = opt.getN1();
    }

    @Override
    public void visit(EnumAssignOpt_e opt) {
        enumAssignedValue = null;
    }

    @Override
    public void visit(EnumItem item) {
        if (!enumScopeOpened || currentEnumTypeObj == null) return;

        String constName = item.getI1();
        int val = (enumAssignedValue != null) ? enumAssignedValue : enumNextValue;

        // (1) Ime konstante ne sme da se ponovi unutar ISTOG enum-a
        Obj ex = Tab.currentScope().findSymbol(constName);
        if (ex != null && ex != Tab.noObj) {
            report_error("Enum konstanta '" + constName + "' vec postoji u '" + currentEnumName + "'", item);
            return;
        }

        // (2) Vrednost mora biti jedinstvena unutar ISTOG enum-a
        if (enumUsedValues.contains(val)) {
            report_error("Vrednost " + val + " vec postoji u enum-u '" + currentEnumName + "'", item);
            return;
        }

        // Upisi konstantu u ENUM scope kao Obj.Con tipa int
        Obj con = Tab.insert(Obj.Con, constName, Tab.intType);
        con.setAdr(val);

        enumUsedValues.add(val);
        enumNextValue = val + 1;
        enumAssignedValue = null;
    }

    @Override
    public void visit(EnumDecl e) {
        // zatvori scope samo ako je otvoren
        if (enumScopeOpened) {
            // "zakaci" konstante kao lokalne simbole enum tipa
            if (currentEnumTypeObj != null) {
                Tab.chainLocalSymbols(currentEnumTypeObj);
            }
            Tab.closeScope();
        }

        enumScopeOpened = false;
        currentEnumTypeObj = null;
        currentEnumName = null;
        enumAssignedValue = null;
        enumNextValue = 0;
        enumUsedValues.clear();
    }

    //Context conditions

    //FACTOR

    @Override
    public void visit(Factor_num n)  { n.struct = Tab.intType; }
    @Override
    public void visit(Factor_char n) { n.struct = Tab.charType; }
    @Override
    public void visit(Factor_bool n) { n.struct = booleanType; }

    @Override
    public void visit(Factor_des f) {
        Obj o = f.getDesignator().obj;
        if (o == null || o == Tab.noObj) {
            f.struct = Tab.noType;
            return;
        }

        if (f.getFactorCallOpt() instanceof FactorCallOpt_call) {
            // Designator(...) kao poziv funkcije/metode
            if (o.getKind() != Obj.Meth) {
                report_error("Poziv je dozvoljen samo nad metodom", f);
                f.struct = Tab.noType;
            } else {
                // upisi target u top frame
                if (!callStack.isEmpty()) callStack.peek().target = o;
                f.struct = o.getType(); // tip faktora je povratni tip metode
            }
        } else {
            // Designator kao vrednost
            f.struct = o.getType();
        }
    }
    @Override
    public void visit(CallEnd ce) {
        if (callStack.isEmpty()) return;

        CallFrame fr = callStack.pop();
        Obj target = fr.target;
        ArrayList<Struct> args = fr.args;

        if (target == null || target == Tab.noObj) return;

        // mora biti metoda
        if (target.getKind() != Obj.Meth) {
            report_error("Poziv neadekvatnog designatora (nije metoda): " + target.getName(), ce);
            return;
        }

        // specijalne chr/ord/len
        if (checkStandardCall(target, args, ce)) return;

        // formali po fpPos
        ArrayList<Obj> formals = new ArrayList<>();
        for (Obj s : target.getLocalSymbols()) {
            if (s.getFpPos() > 0) formals.add(s);
        }
        formals.sort((a, b) -> Integer.compare(a.getFpPos(), b.getFpPos()));

        int expected = target.getLevel();
        int got = (args == null) ? 0 : args.size();

        if (expected != got) {
            report_error("Pogresan broj argumenata u pozivu '" + target.getName() +
                    "' (ocekivano " + expected + ", dobijeno " + got + ")", ce);
            return;
        }

        for (int i = 0; i < expected; i++) {
            Struct actual = args.get(i);
            Struct formal = formals.get(i).getType();

            if (actual == null || actual == Tab.noType) continue;

            // B nivo: kompatibilno pri dodeli
            if (!actual.assignableTo(formal)) {
                report_error("Argument #" + (i + 1) + " u pozivu '" + target.getName() +
                        "' nije kompatibilan (ocekivano " + typeToString(formal) +
                        ", dobijeno " + typeToString(actual) + ")", ce);
            }
        }
    }


    @Override
    public void visit(Factor_paren factorParen){
        factorParen.struct = factorParen.getExpr().struct;
    }

    @Override
    public void visit(Factor_new n) {
        Struct tNew = Tab.noType;
        Type tNode = n.getType();

        if (tNode instanceof Type_int) tNew = Tab.intType;
        else if (tNode instanceof Type_char) tNew = Tab.charType;
        else if (tNode instanceof Type_bool) tNew = booleanType;
        else if (tNode instanceof Type_ident) {
            Obj o = Tab.find(((Type_ident)tNode).getI1());
            if (o == Tab.noObj || o.getKind() != Obj.Type) {
                report_error("Nepoznat tip u new: " + ((Type_ident)tNode).getI1(), n);
                n.struct = Tab.noType;
                return;
            }
            tNew = o.getType();
        }

        // 2) sad obradi NewArrayOpt
        NewArrayOpt opt = n.getNewArrayOpt();

        if (opt instanceof NewArrayOpt_arr) {
            Struct idxT = ((NewArrayOpt_arr)opt).getExpr().struct;
            if (idxT != Tab.intType) {
                report_error("Velicina niza u new mora biti int", n);
                n.struct = Tab.noType;
                return;
            }
            n.struct = new Struct(Struct.Array, tNew);
        } else {
            // NewArrayOpt_obj
            report_error("new Type (bez []) nije podrzan u ovom jeziku", n);
            n.struct = Tab.noType;
        }
    }

    //DESIGNATOR

    @Override
    public void visit(DesignatorStatement_assign assign) {
        // 1) uzmi destinaciju i izvor
        Obj dst = (assign.getDesignator() != null) ? assign.getDesignator().obj : null;
        Struct src = (assign.getExpr() != null) ? assign.getExpr().struct : null;

        // 2) ako je designator vec bio neispravan (nije deklarisan, pogresan sufiks...)
        // Designator.visit je vec prijavio gresku, ovde samo prekini da ne pukne.
        if (dst == null || dst == Tab.noObj) return;

        // 3) ako Expr nije izracunao struct (neki Expr-cvor ti fali ili je vec pukao)
        if (src == null) {
            report_error("Interna greska: Expr nema izracunat tip (struct == null)", assign);
            return;
        }
        if (src == Tab.noType) return; // vec imas gresku iz izraza, nema smisla dalje

        // 4) mora biti promenljiva ili element niza
        int kind = dst.getKind();
        if (kind != Obj.Var && kind != Obj.Elem) {
            report_error("Dodela u neadekvatnu promenljivu " + dst.getName(), assign);
            return;
        }

        // 5) provera kompatibilnosti pri dodeli
        if (!src.assignableTo(dst.getType())) {
            report_error("Nekompatibilni tipovi pri dodeli " + dst.getName()
                    + " (ocekivano " + typeToString(dst.getType())
                    + ", dobijeno " + typeToString(src) + ")", assign);
        }
    }

    @Override
    public void visit(DesignatorStatement_inc inc){
        int kind = inc.getDesignator().obj.getKind();
        if(kind != Obj.Var && kind != Obj.Elem){
            report_error("Inkrementacija neadekvatne promenljive " + inc.getDesignator().obj.getName(), inc);
        }
        else if(!inc.getDesignator().obj.getType().equals(Tab.intType)){
            report_error("Inkrementacija je moguca samo za tip int: " + inc.getDesignator().obj.getName(), inc);
        }
    }

    @Override
    public void visit(DesignatorStatement_dec dec){
        int kind = dec.getDesignator().obj.getKind();
        if(kind != Obj.Var && kind != Obj.Elem){
            report_error("Dekrementacija neadekvatne promenljive " + dec.getDesignator().obj.getName(), dec);
        }
        else if(!dec.getDesignator().obj.getType().equals(Tab.intType)){
            report_error("Dekrementacija je moguca samo za tip int: " + dec.getDesignator().obj.getName(), dec);
        }
    }


    @Override
    public void visit(Designator d) {
        // 1) baza: IDENT
        Obj cur = Tab.find(d.getI1());
        if (cur == Tab.noObj) {
            report_error("Nije deklarisano ime '" + d.getI1() + "'", d);
            d.obj = Tab.noObj;
            return;
        }
        if (cur.getKind() != Obj.Var && cur.getKind() != Obj.Con && cur.getKind() != Obj.Meth && cur.getKind() != Obj.Type) {
            report_error("Neadekvatna upotreba imena '" + d.getI1() + "'", d);
            d.obj = Tab.noObj;
            return;
        }
        DesSuffixList list = d.getDesSuffixList();

        ArrayList<DesSuffix> suffixes = new ArrayList<>();
        while (list instanceof DesSuffixList_rec) {
            DesSuffixList_rec rec = (DesSuffixList_rec) list;
            suffixes.add(rec.getDesSuffix());     // skupljamo sufikse
            list = rec.getDesSuffixList();        // idi na prethodni deo liste
        }

        Collections.reverse(suffixes);

        for (DesSuffix s : suffixes) {

            if (cur == Tab.noObj) break;

            if (s instanceof DesSuffix_index) {
                DesSuffix_index idx = (DesSuffix_index) s;

                if (cur.getType().getKind() != Struct.Array) {
                    report_error("Indeksiranje je dozvoljeno samo nad nizom", idx);
                    cur = Tab.noObj;
                    break;
                }

                Struct tIndex = idx.getExpr().struct;
                if (tIndex == null || tIndex != Tab.intType) {
                    report_error("Indeks niza mora biti tipa int", idx);
                    cur = Tab.noObj;
                    break;
                }

                cur = new Obj(Obj.Elem, cur.getName() + "[$]", cur.getType().getElemType());
            }
            else if (s instanceof DesSuffix_length) {
                if(cur.getType().getKind() != Struct.Array){
                    report_error("Length je dozvoljeno samo nad nizom", s);
                    cur = Tab.noObj;
                    break;
                }
                cur = new Obj(Obj.Con, cur.getName() + ".length", Tab.intType);
                cur.setAdr(0);
            }
            else if (s instanceof DesSuffix_dot) {
                DesSuffix_dot dot = (DesSuffix_dot) s;
                String name = dot.getI1();
                if(cur.getKind() != Obj.Type || cur.getType().getKind() != Struct.Enum){
                    report_error("Dot je dozvoljen samo nad enum tipom", s);
                    cur = Tab.noObj;
                    break;
                }
                Obj found = null;
                for(Obj o : cur.getLocalSymbols()){
                    if(o.getName().equals(name)){
                        found = o;
                        break;
                    }
                }
                if(found == null){
                    report_error("Enum '" + cur.getName() + "' nema konstanta '" + name + "'", s);
                    cur = Tab.noObj;
                    break;
                }
                cur = found;
            }
            else {
                report_error("Nepoznat sufiks designatora", s);
                cur = Tab.noObj;
                break;
            }
        }
        d.obj = cur;
    }

    @Override
    public void visit(DesignatorStatement_call call) {
        Obj o = call.getDesignator().obj;
        if (o == null || o == Tab.noObj) return;

        if (o.getKind() != Obj.Meth) {
            report_error("Poziv neadekvatnog designatora (nije metoda): " + o.getName(), call);
            return;
        }

        // upisi target u top frame
        if (!callStack.isEmpty()) callStack.peek().target = o;
    }

    //UNARYEXPR

    @Override
    public void visit(UnaryExpr_fact n) {
        n.struct = n.getFactor().struct;
    }
    @Override
    public void visit(UnaryExpr_minus n) {
        Struct t = n.getUnaryExpr().struct;
        if (t != Tab.intType) {
            report_error("Unary minus je moguce samo za tip int", n);
            n.struct = Tab.noType;
        } else {
            n.struct = Tab.intType;
        }
    }

    @Override
    public void visit(UnaryExpr_not n) {
        Struct t = n.getUnaryExpr().struct;
        if (t  != booleanType) {
            report_error("Operator '!' je moguce samo za tip bool", n);
            n.struct = Tab.noType;
        } else {
            n.struct = booleanType;
        }
    }


    //ADDEXPR
    @Override
    public void visit(AddExpr_one addExprOne){
        addExprOne.struct = addExprOne.getMulExpr().struct;
    }

    @Override
    public void visit(AddExpr_plus addExprPlus){
        Struct left = addExprPlus.getAddExpr().struct;
        Struct right = addExprPlus.getMulExpr().struct;
        if(left.equals(right)){
            addExprPlus.struct = left;
        }
        else{
            report_error("Operator '+' je moguce samo za tip int", addExprPlus);
            addExprPlus.struct = Tab.noType;
        }
    }

    @Override
    public void visit(AddExpr_minus addExprMinus){
        Struct left = addExprMinus.getAddExpr().struct;
        Struct right = addExprMinus.getMulExpr().struct;
        if(left.equals(right)){
            addExprMinus.struct = left;
        }
        else{
            report_error("Operator '+' je moguce samo za tip int", addExprMinus);
            addExprMinus.struct = Tab.noType;
        }
    }


    //MULEXPR
    @Override
    public void visit(MulExpr_one mulExprOne){
        mulExprOne.struct = mulExprOne.getUnaryExpr().struct;
    }

    @Override
    public void visit(MulExpr_mul mulExprMul){
        Struct left = mulExprMul.getMulExpr().struct;
        Struct right = mulExprMul.getUnaryExpr().struct;
        if(left.equals(right)){
            mulExprMul.struct = Tab.intType;
        }
        else{
            report_error("Operator '*' je moguce samo za tip int", mulExprMul);
            mulExprMul.struct = Tab.noType;
        }

    }

    @Override
    public void visit(MulExpr_div mulExprDiv){
        Struct left = mulExprDiv.getMulExpr().struct;
        Struct right = mulExprDiv.getUnaryExpr().struct;
        if(left.equals(right)){
            mulExprDiv.struct = Tab.intType;
        }
        else{
            report_error("Operator '*' je moguce samo za tip int", mulExprDiv);
            mulExprDiv.struct = Tab.noType;
        }

    }

    @Override
    public void visit(MulExpr_mod mulExprMod){
        Struct left = mulExprMod.getMulExpr().struct;
        Struct right = mulExprMod.getUnaryExpr().struct;
        if(left.equals(right)){
            mulExprMod.struct = Tab.intType;
        }
        else{
            report_error("Operator '*' je moguce samo za tip int", mulExprMod);
            mulExprMod.struct = Tab.noType;
        }

    }

    //RELEXPR

    @Override
    public void visit(RelExpr_rel n) {
        Struct left = n.getAddExpr().struct;
        Struct right = n.getAddExpr1().struct;

        if (left == null || right == null || left == Tab.noType || right == Tab.noType) {
            n.struct = Tab.noType;
            return;
        }

        boolean isEq = (n.getRelop() instanceof Relop_eq) || (n.getRelop() instanceof Relop_neq);
        boolean isOrd = (n.getRelop() instanceof Relop_lt) ||
                (n.getRelop() instanceof Relop_leq) ||
                (n.getRelop() instanceof Relop_gt) ||
                (n.getRelop() instanceof Relop_geq);

        if (isEq) {
            // == i != : dozvoli kompatibilne tipove (uključujući nizove)
            if (!left.compatibleWith(right)) {
                report_error("Operator ==/!= zahteva kompatibilne tipove", n);
                n.struct = Tab.noType;
                return;
            }
            n.struct = booleanType;
            return;
        }

        if (isOrd) {
            // <, <=, >, >= : po pravilu samo int (najbezbednije)
            if (left != Tab.intType || right != Tab.intType) {
                report_error("Relacijski operatori <,<=,>,>= su dozvoljeni samo za int", n);
                n.struct = Tab.noType;
                return;
            }
            n.struct = booleanType;
            return;
        }

        // Ako upadne neki nepoznat relop (ne bi trebalo)
        report_error("Nepoznat relacijski operator", n);
        n.struct = Tab.noType;
    }

    @Override
    public void visit(RelExpr_add relExprAdd){
        relExprAdd.struct = relExprAdd.getAddExpr().struct;
    }

    //ANDEXPR
    @Override
    public void visit(AndExpr_rel andExprRel){
        andExprRel.struct = andExprRel.getRelExpr().struct;
    }

    @Override
    public void visit(AndExpr_and n){
        Struct left = n.getAndExpr().struct;
        Struct right = n.getRelExpr().struct;
        if(left == null || right == null || left == Tab.noType || right == Tab.noType){
            n.struct = Tab.noType;
            return;
        }
        if(left != booleanType || right != booleanType){
            report_error("Operator && je moguce samo za tip boolean", n);
            n.struct = Tab.noType;
            return;
        }
        n.struct = booleanType;
    }


    //OREXPR
    @Override
    public void visit(OrExpr_and orExprAnd){
        orExprAnd.struct = orExprAnd.getAndExpr().struct;
    }

    @Override
    public void visit(OrExpr_or n){
        Struct left = n.getOrExpr().struct;
        Struct right = n.getAndExpr().struct;
        if(left == null || right == null || left == Tab.noType || right == Tab.noType){
            n.struct = Tab.noType;
            return;
        }
        if(left != booleanType || right != booleanType){
            report_error("Operator || je moguce samo za tip boolean", n);
            n.struct = Tab.noType;
            return;
        }
        n.struct = booleanType;
    }

    //EXPR
    @Override
    public void visit(Expr_or exprOr){
        exprOr.struct = exprOr.getOrExpr().struct;
    }

    @Override
    public void visit(Expr_ternary t){
        Struct cond = t.getOrExpr().struct;
        Struct t1 = t.getExpr().struct;
        Struct t2 = t.getExpr1().struct;

        if(cond == null || t1 == null || t2 == null ||
                cond == Tab.noType || t1 == Tab.noType || t2 == Tab.noType){
            t.struct = Tab.noType;
            return;
        }

        if(cond != booleanType){
            report_error("Uslov ternarnog operatora mora biti boolean", t);
            t.struct = Tab.noType;
            return;
        }

        // B nivo: moraju biti ISTOG tipa (ekvivalentni)
        if(!equiv(t1,t2)){
            report_error("Drugi i treci operand ternarnog operatora moraju biti istog tipa (dobijeno "
                    + typeToString(t1) + " i " + typeToString(t2) + ")", t);
            t.struct = Tab.noType;
            return;
        }

        t.struct = t1;
    }

    //STATEMETS

    @Override
    public void visit(Statement_read read){
        int kind = read.getDesignator().obj.getKind();
        Struct t = read.getDesignator().obj.getType();
        if(kind != Obj.Var && kind != Obj.Elem){
            report_error("Citanje neadekvatne promenljive " + read.getDesignator().obj.getName(), read);
        }
        else if(!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(booleanType)){
             report_error("Citanje je moguce samo za tipove int, char i boolean: " + read.getDesignator().obj.getName(), read);
        }
    }

    @Override
    public void visit(Statement_print1 print1){
        Struct t = print1.getExpr().struct;
        if(!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(booleanType)){
            report_error("Pisanje je moguce samo za tipove int, char i boolean", print1);
        }
    }

    @Override
    public void visit(Statement_print2 print2){
        Struct t = print2.getExpr().struct;
        if(!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(booleanType)){
            report_error("Pisanje je moguce samo za tipove int, char i boolean", print2);
        }
    }

    @Override
    public void visit(Statement_return0 r) {
        // return ne sme van metode
        if (currentMethod == null) {
            report_error("return nije dozvoljen van tela metode", r);
            return;
        }

        returnHappened = true;

        // return bez izraza => metoda mora biti void
        if (currentMethod.getType() != Tab.noType) {
            report_error("return bez izraza nije dozvoljen (ocekujem "
                    + typeToString(currentMethod.getType()) + ")", r);
        }
    }

    @Override
    public void visit(Statement_return1 r) {
        // return ne sme van metode
        if (currentMethod == null) {
            report_error("return nije dozvoljen van tela metode", r);
            return;
        }

        returnHappened = true;

        // void metoda ne sme return Expr
        if (currentMethod.getType() == Tab.noType) {
            report_error("return sa izrazom nije dozvoljen u void metodi", r);
            return;
        }

        Struct exprT = r.getExpr().struct;
        Struct methT = currentMethod.getType();

        if (exprT == null) {
            report_error("Interna greska: return expr nema izracunat tip", r);
            return;
        }
        if (exprT == Tab.noType) return; // vec prijavljena greska u izrazu

        // B nivo: Expr mora biti EKVIVALENTAN povratnom tipu metode
        if (!equiv(exprT, methT)) {
            report_error("Pogresan tip return izraza (ocekujem "
                    + typeToString(methT) + " a dobio sam " + typeToString(exprT) + ")", r);
        } else {
            returnWithValue = true;
        }
    }

    @Override
    public void visit(LoopStart n) {
        loopCnt++;
    }

    @Override
    public void visit(Statement_for n) {
        loopCnt--;

        ForCondOpt opt = n.getForCondOpt();
        if(opt instanceof ForCondOpt_yes){
            Struct condT = ((ForCondOpt_yes) opt).getOrExpr().struct;
            if (condT == null || condT == Tab.noType) return;
            if (condT != booleanType) {
                report_error("Uslov u for naredbi mora biti tipa boolean", n);
            }
        }
    }

    @Override
    public void visit(Statement_break n) {
        if (loopCnt == 0 && switchDepth == 0) {
            report_error("break nije dozvoljen van petlje ili switcha", n);
        }
    }

    @Override
    public void visit(Statement_continue n) {
        if (loopCnt == 0) {
            report_error("continue nije dozvoljen van petlje", n);
        }
    }
    @Override
    public void visit(SwitchStart n) {
        switchDepth++;
        caseLabels = new java.util.HashSet<>();
    }

    @Override
    public void visit(Statement_switch n) {
        // switch(expr) -> expr mora biti int (jer case je NUMBER)
        Struct t = n.getExpr().struct;
        if (t != null && t != Tab.noType && t != Tab.intType) {
            report_error("switch izraz mora biti tipa int", n);
        }

        switchDepth--;
        caseLabels = null;
    }

    @Override
    public void visit(CaseBlock n) {
        if (caseLabels == null) return;
        int lab = n.getN1(); // NUMBER getter - u tvom AST-u se zove getN1()
        if (!caseLabels.add(lab)) {
            report_error("Duplirana case labela: " + lab, n);
        }
    }

    //ACTPARS

    @Override
    public void visit(CallStart cs) {
        // Novi poziv: push frame na stog (target ce biti postavljen u Factor_des ili DesignatorStatement_call)
        callStack.push(new CallFrame());
    }

    @Override
    public void visit(ActArg actArg) {
        if (callStack.isEmpty()) return;

        Struct t = actArg.getExpr().struct;
        if (t == null) t = Tab.noType; // da ne pukne ako Expr nije izracunao tip
        callStack.peek().args.add(t);
    }

    @Override
    public void visit(Statement_if stmtIf) {
        Struct cond = stmtIf.getOrExpr().struct;
        if (cond == null || cond == Tab.noType) return;
        if (cond != booleanType) {
            report_error("Uslov u if naredbi mora biti tipa boolean", stmtIf);
        }
    }


}



