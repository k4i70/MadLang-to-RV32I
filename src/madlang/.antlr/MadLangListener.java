// Generated from /Users/andrewminer/Desktop/College/Semester8/CS536/P5 2/src/madlang/MadLang.g4 by ANTLR 4.13.1
import org.antlr.v4.runtime.tree.ParseTreeListener;

/**
 * This interface defines a complete listener for a parse tree produced by
 * {@link MadLangParser}.
 */
public interface MadLangListener extends ParseTreeListener {
	/**
	 * Enter a parse tree produced by {@link MadLangParser#program}.
	 * @param ctx the parse tree
	 */
	void enterProgram(MadLangParser.ProgramContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#program}.
	 * @param ctx the parse tree
	 */
	void exitProgram(MadLangParser.ProgramContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#declaration}.
	 * @param ctx the parse tree
	 */
	void enterDeclaration(MadLangParser.DeclarationContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#declaration}.
	 * @param ctx the parse tree
	 */
	void exitDeclaration(MadLangParser.DeclarationContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#funcDecl}.
	 * @param ctx the parse tree
	 */
	void enterFuncDecl(MadLangParser.FuncDeclContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#funcDecl}.
	 * @param ctx the parse tree
	 */
	void exitFuncDecl(MadLangParser.FuncDeclContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#paramList}.
	 * @param ctx the parse tree
	 */
	void enterParamList(MadLangParser.ParamListContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#paramList}.
	 * @param ctx the parse tree
	 */
	void exitParamList(MadLangParser.ParamListContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#param}.
	 * @param ctx the parse tree
	 */
	void enterParam(MadLangParser.ParamContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#param}.
	 * @param ctx the parse tree
	 */
	void exitParam(MadLangParser.ParamContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#varDecl}.
	 * @param ctx the parse tree
	 */
	void enterVarDecl(MadLangParser.VarDeclContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#varDecl}.
	 * @param ctx the parse tree
	 */
	void exitVarDecl(MadLangParser.VarDeclContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#varType}.
	 * @param ctx the parse tree
	 */
	void enterVarType(MadLangParser.VarTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#varType}.
	 * @param ctx the parse tree
	 */
	void exitVarType(MadLangParser.VarTypeContext ctx);
	/**
	 * Enter a parse tree produced by the {@code blockStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void enterBlockStmt(MadLangParser.BlockStmtContext ctx);
	/**
	 * Exit a parse tree produced by the {@code blockStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void exitBlockStmt(MadLangParser.BlockStmtContext ctx);
	/**
	 * Enter a parse tree produced by the {@code ifStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void enterIfStmt(MadLangParser.IfStmtContext ctx);
	/**
	 * Exit a parse tree produced by the {@code ifStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void exitIfStmt(MadLangParser.IfStmtContext ctx);
	/**
	 * Enter a parse tree produced by the {@code whileStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void enterWhileStmt(MadLangParser.WhileStmtContext ctx);
	/**
	 * Exit a parse tree produced by the {@code whileStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void exitWhileStmt(MadLangParser.WhileStmtContext ctx);
	/**
	 * Enter a parse tree produced by the {@code returnStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void enterReturnStmt(MadLangParser.ReturnStmtContext ctx);
	/**
	 * Exit a parse tree produced by the {@code returnStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void exitReturnStmt(MadLangParser.ReturnStmtContext ctx);
	/**
	 * Enter a parse tree produced by the {@code assignStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void enterAssignStmt(MadLangParser.AssignStmtContext ctx);
	/**
	 * Exit a parse tree produced by the {@code assignStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void exitAssignStmt(MadLangParser.AssignStmtContext ctx);
	/**
	 * Enter a parse tree produced by the {@code exprStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void enterExprStmt(MadLangParser.ExprStmtContext ctx);
	/**
	 * Exit a parse tree produced by the {@code exprStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 */
	void exitExprStmt(MadLangParser.ExprStmtContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passAndExpr}
	 * labeled alternative in {@link MadLangParser#expr}.
	 * @param ctx the parse tree
	 */
	void enterPassAndExpr(MadLangParser.PassAndExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passAndExpr}
	 * labeled alternative in {@link MadLangParser#expr}.
	 * @param ctx the parse tree
	 */
	void exitPassAndExpr(MadLangParser.PassAndExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code orExpr}
	 * labeled alternative in {@link MadLangParser#expr}.
	 * @param ctx the parse tree
	 */
	void enterOrExpr(MadLangParser.OrExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code orExpr}
	 * labeled alternative in {@link MadLangParser#expr}.
	 * @param ctx the parse tree
	 */
	void exitOrExpr(MadLangParser.OrExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code andExprRule}
	 * labeled alternative in {@link MadLangParser#andExpr}.
	 * @param ctx the parse tree
	 */
	void enterAndExprRule(MadLangParser.AndExprRuleContext ctx);
	/**
	 * Exit a parse tree produced by the {@code andExprRule}
	 * labeled alternative in {@link MadLangParser#andExpr}.
	 * @param ctx the parse tree
	 */
	void exitAndExprRule(MadLangParser.AndExprRuleContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passEqExpr}
	 * labeled alternative in {@link MadLangParser#andExpr}.
	 * @param ctx the parse tree
	 */
	void enterPassEqExpr(MadLangParser.PassEqExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passEqExpr}
	 * labeled alternative in {@link MadLangParser#andExpr}.
	 * @param ctx the parse tree
	 */
	void exitPassEqExpr(MadLangParser.PassEqExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code eqExprRule}
	 * labeled alternative in {@link MadLangParser#eqExpr}.
	 * @param ctx the parse tree
	 */
	void enterEqExprRule(MadLangParser.EqExprRuleContext ctx);
	/**
	 * Exit a parse tree produced by the {@code eqExprRule}
	 * labeled alternative in {@link MadLangParser#eqExpr}.
	 * @param ctx the parse tree
	 */
	void exitEqExprRule(MadLangParser.EqExprRuleContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passRelExpr}
	 * labeled alternative in {@link MadLangParser#eqExpr}.
	 * @param ctx the parse tree
	 */
	void enterPassRelExpr(MadLangParser.PassRelExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passRelExpr}
	 * labeled alternative in {@link MadLangParser#eqExpr}.
	 * @param ctx the parse tree
	 */
	void exitPassRelExpr(MadLangParser.PassRelExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code relExprRule}
	 * labeled alternative in {@link MadLangParser#relExpr}.
	 * @param ctx the parse tree
	 */
	void enterRelExprRule(MadLangParser.RelExprRuleContext ctx);
	/**
	 * Exit a parse tree produced by the {@code relExprRule}
	 * labeled alternative in {@link MadLangParser#relExpr}.
	 * @param ctx the parse tree
	 */
	void exitRelExprRule(MadLangParser.RelExprRuleContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passAddExpr}
	 * labeled alternative in {@link MadLangParser#relExpr}.
	 * @param ctx the parse tree
	 */
	void enterPassAddExpr(MadLangParser.PassAddExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passAddExpr}
	 * labeled alternative in {@link MadLangParser#relExpr}.
	 * @param ctx the parse tree
	 */
	void exitPassAddExpr(MadLangParser.PassAddExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passMulExpr}
	 * labeled alternative in {@link MadLangParser#addExpr}.
	 * @param ctx the parse tree
	 */
	void enterPassMulExpr(MadLangParser.PassMulExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passMulExpr}
	 * labeled alternative in {@link MadLangParser#addExpr}.
	 * @param ctx the parse tree
	 */
	void exitPassMulExpr(MadLangParser.PassMulExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code addExprRule}
	 * labeled alternative in {@link MadLangParser#addExpr}.
	 * @param ctx the parse tree
	 */
	void enterAddExprRule(MadLangParser.AddExprRuleContext ctx);
	/**
	 * Exit a parse tree produced by the {@code addExprRule}
	 * labeled alternative in {@link MadLangParser#addExpr}.
	 * @param ctx the parse tree
	 */
	void exitAddExprRule(MadLangParser.AddExprRuleContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passUnaryExpr}
	 * labeled alternative in {@link MadLangParser#mulExpr}.
	 * @param ctx the parse tree
	 */
	void enterPassUnaryExpr(MadLangParser.PassUnaryExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passUnaryExpr}
	 * labeled alternative in {@link MadLangParser#mulExpr}.
	 * @param ctx the parse tree
	 */
	void exitPassUnaryExpr(MadLangParser.PassUnaryExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code mulExprRule}
	 * labeled alternative in {@link MadLangParser#mulExpr}.
	 * @param ctx the parse tree
	 */
	void enterMulExprRule(MadLangParser.MulExprRuleContext ctx);
	/**
	 * Exit a parse tree produced by the {@code mulExprRule}
	 * labeled alternative in {@link MadLangParser#mulExpr}.
	 * @param ctx the parse tree
	 */
	void exitMulExprRule(MadLangParser.MulExprRuleContext ctx);
	/**
	 * Enter a parse tree produced by the {@code notExpr}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 */
	void enterNotExpr(MadLangParser.NotExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code notExpr}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 */
	void exitNotExpr(MadLangParser.NotExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code negExpr}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 */
	void enterNegExpr(MadLangParser.NegExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code negExpr}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 */
	void exitNegExpr(MadLangParser.NegExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code passPrimary}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 */
	void enterPassPrimary(MadLangParser.PassPrimaryContext ctx);
	/**
	 * Exit a parse tree produced by the {@code passPrimary}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 */
	void exitPassPrimary(MadLangParser.PassPrimaryContext ctx);
	/**
	 * Enter a parse tree produced by the {@code intLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterIntLit(MadLangParser.IntLitContext ctx);
	/**
	 * Exit a parse tree produced by the {@code intLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitIntLit(MadLangParser.IntLitContext ctx);
	/**
	 * Enter a parse tree produced by the {@code trueLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterTrueLit(MadLangParser.TrueLitContext ctx);
	/**
	 * Exit a parse tree produced by the {@code trueLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitTrueLit(MadLangParser.TrueLitContext ctx);
	/**
	 * Enter a parse tree produced by the {@code falseLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterFalseLit(MadLangParser.FalseLitContext ctx);
	/**
	 * Exit a parse tree produced by the {@code falseLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitFalseLit(MadLangParser.FalseLitContext ctx);
	/**
	 * Enter a parse tree produced by the {@code outputExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterOutputExpr(MadLangParser.OutputExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code outputExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitOutputExpr(MadLangParser.OutputExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code inputExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterInputExpr(MadLangParser.InputExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code inputExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitInputExpr(MadLangParser.InputExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code callExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterCallExpr(MadLangParser.CallExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code callExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitCallExpr(MadLangParser.CallExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code varExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterVarExpr(MadLangParser.VarExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code varExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitVarExpr(MadLangParser.VarExprContext ctx);
	/**
	 * Enter a parse tree produced by the {@code groupExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void enterGroupExpr(MadLangParser.GroupExprContext ctx);
	/**
	 * Exit a parse tree produced by the {@code groupExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 */
	void exitGroupExpr(MadLangParser.GroupExprContext ctx);
	/**
	 * Enter a parse tree produced by {@link MadLangParser#argList}.
	 * @param ctx the parse tree
	 */
	void enterArgList(MadLangParser.ArgListContext ctx);
	/**
	 * Exit a parse tree produced by {@link MadLangParser#argList}.
	 * @param ctx the parse tree
	 */
	void exitArgList(MadLangParser.ArgListContext ctx);
}