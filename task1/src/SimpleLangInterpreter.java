import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.*;

public class SimpleLangInterpreter extends AbstractParseTreeVisitor<Integer> implements SimpleLangVisitor<Integer> {

    private final Map<String, SimpleLangParser.FunctionDecContext> global_funcs = new HashMap<>();
    private final Stack<Map<String, Integer>> frames = new Stack<>();
    private final Map<String, FunctionSignature> signatures = new HashMap<>();

    private static final String TYPE_INT = "int";
    private static final String TYPE_BOOL = "bool";
    private static final String TYPE_UNIT = "unit";

    private static final class FunctionSignature {
        final String name;
        final String returnType;
        final List<Param> params;
        final SimpleLangParser.FunctionDecContext ctx;

        FunctionSignature(String name,
                          String returnType,
                          List<Param> params,
                          SimpleLangParser.FunctionDecContext ctx) {
            this.name = name;
            this.returnType = returnType;
            this.params = params;
            this.ctx = ctx;
        }
    }

    private static final class Param {
        final String name;
        final String type;

        Param(String name, String type) {
            this.name = name;
            this.type = type;
        }
    }

    public Integer visitProgram(SimpleLangParser.ProgContext ctx, String[] args)
    {

        global_funcs.clear();
        signatures.clear();

        for (SimpleLangParser.DecContext decCtx : ctx.dec()) {
            SimpleLangParser.FunctionDecContext funcDec = (SimpleLangParser.FunctionDecContext) decCtx;
            String name = funcDec.Idfr().getText();
            if (global_funcs.containsKey(name)) {
                throw new RuntimeException("duplicate function ");
            }
            global_funcs.put(name, funcDec);
            signatures.put(name, buildSignature(funcDec));
        }

        runTypeChecker();

        SimpleLangParser.FunctionDecContext main = global_funcs.get("main");
        if (main == null) {
            throw new RuntimeException("Main is missing");
        }

        List<SimpleLangParser.Typed_idfrContext> params = Collections.emptyList();
        if (main.vardec() instanceof SimpleLangParser.VarDecListContext) {
            params = ((SimpleLangParser.VarDecListContext) main.vardec()).typed_idfr();
        }
        if (params.size() != args.length) {
            throw new RuntimeException("wrong number of main args");
        }

        List<Integer> argValues = new ArrayList<>(args.length);
        for (String arg : args) {
            if ("true".equals(arg)) {
                argValues.add(1);
            } else if ("false".equals(arg)) {
                argValues.add(0);
            } else {
                argValues.add(Integer.parseInt(arg));
            }
        }

        return invokeFunction(main, params, argValues);
    }

    @Override public Integer visitInvokeExpr(SimpleLangParser.InvokeExprContext ctx)
    {

        String name = ctx.Idfr().getText();
        SimpleLangParser.FunctionDecContext target = global_funcs.get(name);
        if (target == null) {
            throw new RuntimeException("unknown function ");
        }

        List<SimpleLangParser.Typed_idfrContext> params = Collections.emptyList();
        if (target.vardec() instanceof SimpleLangParser.VarDecListContext) {
            params = ((SimpleLangParser.VarDecListContext) target.vardec()).typed_idfr();
        }

        List<SimpleLangParser.ExpContext> args = Collections.emptyList();
        if (ctx.args() instanceof SimpleLangParser.ArgsListContext) {
            args = ((SimpleLangParser.ArgsListContext) ctx.args()).exp();
        }

        if (params.size() != args.size()) {
            throw new RuntimeException("wrong arg count" );
        }

        List<Integer> values = new ArrayList<>(args.size());
        for (SimpleLangParser.ExpContext argExp : args) {
            values.add(visit(argExp));
        }

        return invokeFunction(target, params, values);
    }

    private Integer invokeFunction(SimpleLangParser.FunctionDecContext decCtx,
                                   List<SimpleLangParser.Typed_idfrContext> params,
                                   List<Integer> argValues)
    {

        Map<String, Integer> frame = new HashMap<>();
        Set<String> paramNames = new HashSet<>();
        for (int i = 0; i < params.size(); ++i) {
            String paramName = params.get(i).Idfr().getText();
            if (paramNames.contains(paramName)) {
                throw new RuntimeException("duplicate parameter ");
            }
            if (global_funcs.containsKey(paramName)) {
                throw new RuntimeException("parameter shadows function " );
            }
            paramNames.add(paramName);
            frame.put(paramName, argValues.get(i));
        }

        frames.push(frame);
        try {
            return visit(decCtx.body());
        } finally {
            frames.pop();
        }
    }

    @Override public Integer visitProg(SimpleLangParser.ProgContext ctx)
    {
        throw new RuntimeException("Should not be here!");
    }

    public Integer visitDec(SimpleLangParser.DecContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitFunctionDec(SimpleLangParser.FunctionDecContext ctx)
    {
        return visit(ctx.body());
    }

    @Override public Integer visitVarDecList(SimpleLangParser.VarDecListContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitArgsList(SimpleLangParser.ArgsListContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitTyped_idfr(SimpleLangParser.Typed_idfrContext ctx)
    {
        throw new RuntimeException("Should not be here!");
    }

    @Override public Integer visitType(SimpleLangParser.TypeContext ctx)
    {
        throw new RuntimeException("Should not be here!");
    }

    @Override public Integer visitBodyExpr(SimpleLangParser.BodyExprContext ctx)
    {
        Map<String, Integer> frame = frames.peek();
        if (frame == null) {
            throw new RuntimeException("No frame");
        }

        List<SimpleLangParser.Typed_idfrContext> decls = ctx.typed_idfr();
        for (int i = 0; i < decls.size(); ++i) {
            SimpleLangParser.Typed_idfrContext decl = decls.get(i);
            String name = decl.Idfr().getText();
            if (frame.containsKey(name)) {
                throw new RuntimeException("Duplicate local " + name);
            }
            if (global_funcs.containsKey(name)) {
                throw new RuntimeException("local shadows function " + name);
            }
            Integer value = visit(ctx.exp(i));
            frame.put(name, value);
        }

        return visit(ctx.ene());
    }

    @Override public Integer visitBlockRule(SimpleLangParser.BlockRuleContext ctx)
    {
        return visit(ctx.ene());
    }

    @Override public Integer visitExprSeq(SimpleLangParser.ExprSeqContext ctx)
    {
        Integer result = 0;
        for (SimpleLangParser.ExpContext expCtx : ctx.exp()) {
            Integer value = visit(expCtx);
            if (value != null) {
                result = value;
            }
        }
        return result;
    }

    @Override public Integer visitAssignExpr(SimpleLangParser.AssignExprContext ctx)
    {

        String name = ctx.Idfr().getText();
        Map<String, Integer> frame = frames.peek();
        if (frame == null) {
            throw new RuntimeException("missing frame");
        }
        if (!frame.containsKey(name)) {
            throw new RuntimeException("unknown identifier " + name);
        }
        Integer value = visit(ctx.exp());
        frame.put(name, value);
        return value;

    }

    @Override public Integer visitBinOpExpr(SimpleLangParser.BinOpExprContext ctx)
    {

        Integer leftValue = visit(ctx.exp(0));
        Integer rightValue = visit(ctx.exp(1));
        SimpleLangParser.BinopContext binop = ctx.binop();
        if (binop instanceof SimpleLangParser.EqEqBinopContext)
        {
            return (Objects.equals(leftValue, rightValue)) ? 1 : 0;
        }
        else if (binop instanceof SimpleLangParser.LessBinopContext) {
            return (leftValue < rightValue) ? 1 : 0;
        }
        else if (binop instanceof SimpleLangParser.GreaterBinopContext) {
            return (leftValue > rightValue) ? 1 : 0;
        }
        else if (binop instanceof SimpleLangParser.LessEqBinopContext) {
            return (leftValue <= rightValue) ? 1 : 0;
        }
        else if (binop instanceof SimpleLangParser.GreaterEqBinopContext) {
            return (leftValue >= rightValue) ? 1 : 0;
        }
        else if (binop instanceof SimpleLangParser.PlusBinopContext) {
            return leftValue + rightValue;
        }
        else if (binop instanceof SimpleLangParser.MinusBinopContext) {
            return leftValue - rightValue;
        }
        else if (binop instanceof SimpleLangParser.TimesBinopContext) {
            return leftValue * rightValue;
        }
        else if (binop instanceof SimpleLangParser.DivBinopContext) {
            if (rightValue == 0) {
                throw new RuntimeException("divide by zero");
            }
            return leftValue / rightValue;
        }
        else if (binop instanceof SimpleLangParser.AndBinopContext) {
            return ((leftValue != 0 && rightValue != 0) ? 1 : 0);
        }
        else if (binop instanceof SimpleLangParser.OrBinopContext) {
            return ((leftValue != 0 || rightValue != 0) ? 1 : 0);
        }
        else if (binop instanceof SimpleLangParser.XorBinopContext) {
            return (((leftValue != 0) != (rightValue != 0)) ? 1 : 0);
        }
        else {
            throw new RuntimeException("wrong binary op");
        }

    }

    @Override public Integer visitUnOpExpr(SimpleLangParser.UnOpExprContext ctx)
    {
        Integer operand = visit(ctx.exp());
        if (ctx.unop() instanceof SimpleLangParser.NegUnopContext) {
            return -operand;
        } else if (ctx.unop() instanceof SimpleLangParser.NotUnopContext) {
            return (operand == 0) ? 1 : 0;
        } else {
            throw new RuntimeException("wrong unary op");
        }
    }

    @Override public Integer visitNegUnop(SimpleLangParser.NegUnopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitNotUnop(SimpleLangParser.NotUnopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitBlockExpr(SimpleLangParser.BlockExprContext ctx)
    {
        return visit(ctx.block());
    }

    @Override public Integer visitIfExpr(SimpleLangParser.IfExprContext ctx)
    {

        SimpleLangParser.ExpContext cond = ctx.exp();
        Integer condValue = visit(cond);
        if (condValue > 0) {

            SimpleLangParser.BlockContext thenBlock = ctx.block(0);
            return visit(thenBlock);

        } else {

            SimpleLangParser.BlockContext elseBlock = ctx.block(1);
            return visit(elseBlock);

        }

    }

    @Override public Integer visitWhileExpr(SimpleLangParser.WhileExprContext ctx)
    {
        Integer result = 0;
        while (true) {
            Integer condValue = visit(ctx.exp());
            if (condValue == null || condValue == 0) {
                break;
            }
            Integer blockResult = visit(ctx.block());
            if (blockResult != null) {
                result = blockResult;
            }
        }
        return result;
    }

    @Override public Integer visitRepeatExpr(SimpleLangParser.RepeatExprContext ctx)
    {
        Integer result = null;
        do {
            result = visit(ctx.block());
            Integer condValue = visit(ctx.exp());
            if (condValue != null && condValue != 0) {
                break;
            }
        } while (true);
        return result;
    }

    @Override public Integer visitPrintExpr(SimpleLangParser.PrintExprContext ctx)
    {

        SimpleLangParser.ExpContext exp = ctx.exp();
        if (exp instanceof SimpleLangParser.SpaceExprContext) {
            System.out.print(" ");
        } else if (exp instanceof SimpleLangParser.NewLineExprContext) {
            System.out.println();
        } else {
            System.out.print(visit(exp));
        }

        return null;

    }

    @Override public Integer visitSpaceExpr(SimpleLangParser.SpaceExprContext ctx)
    {
        return null;
    }

    @Override public Integer visitNewLineExpr(SimpleLangParser.NewLineExprContext ctx)
    {
        return null;
    }

    @Override public Integer visitSkipExpr(SimpleLangParser.SkipExprContext ctx)
    {
        return null;
    }

    @Override public Integer visitIdExpr(SimpleLangParser.IdExprContext ctx)
    {
        Map<String, Integer> frame = frames.peek();
        if (frame == null) {
            throw new RuntimeException("No frame");
        }
        String name = ctx.Idfr().getText();
        if (!frame.containsKey(name)) {
            throw new RuntimeException("nonexistent identifier ");
        }
        return frame.get(name);
    }

    @Override public Integer visitIntExpr(SimpleLangParser.IntExprContext ctx)
    {

        return Integer.parseInt(ctx.IntLit().getText());

    }

    @Override public Integer visitBoolExpr(SimpleLangParser.BoolExprContext ctx)
    {
        return ctx.BoolLit().getText().equals("true") ? 1 : 0;
    }

    @Override public Integer visitEqEqBinop(SimpleLangParser.EqEqBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitLessBinop(SimpleLangParser.LessBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitGreaterBinop(SimpleLangParser.GreaterBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitLessEqBinop(SimpleLangParser.LessEqBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitGreaterEqBinop(SimpleLangParser.GreaterEqBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitPlusBinop(SimpleLangParser.PlusBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitMinusBinop(SimpleLangParser.MinusBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitTimesBinop(SimpleLangParser.TimesBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitDivBinop(SimpleLangParser.DivBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitAndBinop(SimpleLangParser.AndBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitOrBinop(SimpleLangParser.OrBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    @Override public Integer visitXorBinop(SimpleLangParser.XorBinopContext ctx)
    {
        throw new RuntimeException("should not be called directly");
    }

    private void runTypeChecker()
    {
        FunctionSignature mainSig = signatures.get("main");
        if (mainSig == null) {
            throw new RuntimeException("main missing");
        }
        if (!TYPE_INT.equals(mainSig.returnType)) {
            throw new RuntimeException("main must return int");
        }

        for (FunctionSignature signature : signatures.values()) {
            typeCheckFunction(signature);
        }
    }

    private FunctionSignature buildSignature(SimpleLangParser.FunctionDecContext ctx)
    {
        String returnType = readType(ctx.type());
        List<Param> params = new ArrayList<>();
        Set<String> names = new HashSet<>();

        if (ctx.vardec() instanceof SimpleLangParser.VarDecListContext) {
            List<SimpleLangParser.Typed_idfrContext> typed =
                    ((SimpleLangParser.VarDecListContext) ctx.vardec()).typed_idfr();
            for (SimpleLangParser.Typed_idfrContext paramCtx : typed) {
                String paramType = readType(paramCtx.type());
                if (TYPE_UNIT.equals(paramType)) {
                    throw new RuntimeException("Parameters must be int or bool");
                }
                String name = paramCtx.Idfr().getText();
                if (!names.add(name)) {
                    throw new RuntimeException("Duplicate parameter " );
                }
                if (global_funcs.containsKey(name)) {
                    throw new RuntimeException("Parameter is shadowing function name" );
                }
                params.add(new Param(name, paramType));
            }
        }

        return new FunctionSignature(ctx.Idfr().getText(), returnType, params, ctx);
    }

    private String readType(SimpleLangParser.TypeContext typeCtx)
    {
        String text = typeCtx.getText();
        if ("int".equals(text) || "bool".equals(text) || "unit".equals(text)) {
            return text;
        }
        throw new RuntimeException("Unknown type ");
    }

    private void typeCheckFunction(FunctionSignature signature)
    {
        Map<String, String> scope = new HashMap<>();
        for (Param param : signature.params) {
            scope.put(param.name, param.type);
        }

        SimpleLangParser.BodyExprContext body = (SimpleLangParser.BodyExprContext) signature.ctx.body();
        List<SimpleLangParser.Typed_idfrContext> decls = body.typed_idfr();
        for (int i = 0; i < decls.size(); ++i) {
            SimpleLangParser.Typed_idfrContext decl = decls.get(i);
            String declType = readType(decl.type());
            if (TYPE_UNIT.equals(declType)) {
                throw new RuntimeException("Locals must be int or bool");
            }
            String name = decl.Idfr().getText();
            if (scope.containsKey(name)) {
                throw new RuntimeException("Duplicate local ");
            }
            if (global_funcs.containsKey(name)) {
                throw new RuntimeException("Local is shadowing function name " );
            }
            String initType = typeOfExp(body.exp(i), scope);
            checkTypeMatch(declType, initType);
            scope.put(name, declType);
        }

        String bodyType = typeOfExprSeq((SimpleLangParser.ExprSeqContext) body.ene(), scope);
        checkTypeMatch(signature.returnType, bodyType);
    }

    private String typeOfExprSeq(SimpleLangParser.ExprSeqContext ctx, Map<String, String> scope)
    {
        String result = TYPE_UNIT;
        List<SimpleLangParser.ExpContext> exps = ctx.exp();
        if (exps.isEmpty()) {
            throw new RuntimeException("Empty block");
        }
        for (SimpleLangParser.ExpContext exp : exps) {
            result = typeOfExp(exp, scope);
        }
        return result;
    }

    private String typeOfBlock(SimpleLangParser.BlockContext ctx, Map<String, String> scope)
    {
        SimpleLangParser.BlockRuleContext block = (SimpleLangParser.BlockRuleContext) ctx;
        return typeOfExprSeq((SimpleLangParser.ExprSeqContext) block.ene(), scope);
    }

    private String typeOfExp(SimpleLangParser.ExpContext ctx, Map<String, String> scope)
    {
        if (ctx instanceof SimpleLangParser.AssignExprContext assign) {
            String name = assign.Idfr().getText();
            String varType = scope.get(name);
            if (varType == null) {
                throw new RuntimeException("nonexistent identifier " );
            }
            String rhs = typeOfExp(assign.exp(), scope);
            checkTypeMatch(varType, rhs);
            return TYPE_UNIT;
        }

        else if (ctx instanceof SimpleLangParser.BinOpExprContext binop) {
            return typeOfBinOp(binop, scope);
        }

        else if (ctx instanceof SimpleLangParser.UnOpExprContext unop) {
            return typeOfUnOp(unop, scope);
        }

        else if (ctx instanceof SimpleLangParser.InvokeExprContext invoke) {
            FunctionSignature signature = signatures.get(invoke.Idfr().getText());
            if (signature == null) {
                throw new RuntimeException("Unknown function ");
            }
            List<SimpleLangParser.ExpContext> args = Collections.emptyList();
            if (invoke.args() instanceof SimpleLangParser.ArgsListContext) {
                args = ((SimpleLangParser.ArgsListContext) invoke.args()).exp();
            }
            if (args.size() != signature.params.size()) {
                throw new RuntimeException("Function and args not equal");
            }
            for (int i = 0; i < args.size(); ++i) {
                String argType = typeOfExp(args.get(i), scope);
                checkTypeMatch(signature.params.get(i).type, argType);
            }
            return signature.returnType;
        }

        else if (ctx instanceof SimpleLangParser.BlockExprContext blockExpr) {
            return typeOfBlock(blockExpr.block(), scope);
        }

        else if (ctx instanceof SimpleLangParser.IfExprContext ifCtx) {
            checkBool(typeOfExp(ifCtx.exp(), scope));
            String thenType = typeOfBlock(ifCtx.block(0), scope);
            String elseType = typeOfBlock(ifCtx.block(1), scope);
            checkTypeMatch(thenType, elseType);
            return thenType;
        }

        else if (ctx instanceof SimpleLangParser.WhileExprContext whileCtx) {
            checkBool(typeOfExp(whileCtx.exp(), scope));
            String blockType = typeOfBlock(whileCtx.block(), scope);
            checkTypeMatch(TYPE_UNIT, blockType);
            return TYPE_UNIT;
        }

        else if (ctx instanceof SimpleLangParser.RepeatExprContext repeatCtx) {
            String blockType = typeOfBlock(repeatCtx.block(), scope);
            checkTypeMatch(TYPE_UNIT, blockType);
            checkBool(typeOfExp(repeatCtx.exp(), scope));
            return TYPE_UNIT;
        }

        else if (ctx instanceof SimpleLangParser.PrintExprContext printCtx) {
            boolean literalSpace = printCtx.exp() instanceof SimpleLangParser.SpaceExprContext;
            boolean literalNewLine = printCtx.exp() instanceof SimpleLangParser.NewLineExprContext;
            if (!literalSpace && !literalNewLine) {
                String printed = typeOfExp(printCtx.exp(), scope);
                checkTypeMatch(TYPE_INT, printed);
            }
            return TYPE_UNIT;
        }

        else if (ctx instanceof SimpleLangParser.SpaceExprContext
                || ctx instanceof SimpleLangParser.NewLineExprContext
                || ctx instanceof SimpleLangParser.SkipExprContext) {
            return TYPE_UNIT;
        }

        else if (ctx instanceof SimpleLangParser.IdExprContext idCtx) {
            String type = scope.get(idCtx.Idfr().getText());
            if (type == null) {
                throw new RuntimeException("nonexistent identifier");
            }
            return type;
        }
        else if (ctx instanceof SimpleLangParser.IntExprContext) {
            return TYPE_INT;
        } else if (ctx instanceof SimpleLangParser.BoolExprContext) {
            return TYPE_BOOL;
        }
        throw new RuntimeException("Unknown type");
    }

    private String typeOfBinOp(SimpleLangParser.BinOpExprContext ctx, Map<String, String> scope)
    {
        String left = typeOfExp(ctx.exp(0), scope);
        String right = typeOfExp(ctx.exp(1), scope);
        SimpleLangParser.BinopContext op = ctx.binop();
        if (op instanceof SimpleLangParser.PlusBinopContext
                || op instanceof SimpleLangParser.MinusBinopContext
                || op instanceof SimpleLangParser.TimesBinopContext
                || op instanceof SimpleLangParser.DivBinopContext) {
            checkInt(left);
            checkInt(right);
            return TYPE_INT;
        } else if (op instanceof SimpleLangParser.EqEqBinopContext
                || op instanceof SimpleLangParser.LessBinopContext
                || op instanceof SimpleLangParser.GreaterBinopContext
                || op instanceof SimpleLangParser.LessEqBinopContext
                || op instanceof SimpleLangParser.GreaterEqBinopContext) {
            checkInt(left);
            checkInt(right);
            return TYPE_BOOL;
        } else if (op instanceof SimpleLangParser.AndBinopContext
                || op instanceof SimpleLangParser.OrBinopContext
                || op instanceof SimpleLangParser.XorBinopContext) {
            checkBool(left);
            checkBool(right);
            return TYPE_BOOL;
        }
        throw new RuntimeException("Unknown binary operator");
    }

    private String typeOfUnOp(SimpleLangParser.UnOpExprContext ctx, Map<String, String> scope)
    {
        String operand = typeOfExp(ctx.exp(), scope);
        if (ctx.unop() instanceof SimpleLangParser.NegUnopContext) {
            checkInt(operand);
            return TYPE_INT;
        } else if (ctx.unop() instanceof SimpleLangParser.NotUnopContext) {
            checkBool(operand);
            return TYPE_BOOL;
        }
        throw new RuntimeException("Unknown unary operator");
    }

    private void checkTypeMatch(String expected, String actual)
    {
        if (!expected.equals(actual)) {
            throw new RuntimeException();
        }
    }

    private void checkInt(String type)
    {
        checkTypeMatch(TYPE_INT, type);
    }

    private void checkBool(String type)
    {
        checkTypeMatch(TYPE_BOOL, type);
    }

}
