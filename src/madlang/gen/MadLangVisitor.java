// Generated from src/madlang/MadLang.g4 by ANTLR 4.13.2
package madlang.gen;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link MadLangParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface MadLangVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link MadLangParser#program}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitProgram(MadLangParser.ProgramContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#declaration}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeclaration(MadLangParser.DeclarationContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#funcDecl}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFuncDecl(MadLangParser.FuncDeclContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#paramList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParamList(MadLangParser.ParamListContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#param}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParam(MadLangParser.ParamContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#varDecl}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVarDecl(MadLangParser.VarDeclContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#varType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVarType(MadLangParser.VarTypeContext ctx);
	/**
	 * Visit a parse tree produced by the {@code blockStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockStmt(MadLangParser.BlockStmtContext ctx);
	/**
	 * Visit a parse tree produced by the {@code ifStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitIfStmt(MadLangParser.IfStmtContext ctx);
	/**
	 * Visit a parse tree produced by the {@code whileStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWhileStmt(MadLangParser.WhileStmtContext ctx);
	/**
	 * Visit a parse tree produced by the {@code returnStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitReturnStmt(MadLangParser.ReturnStmtContext ctx);
	/**
	 * Visit a parse tree produced by the {@code assignStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAssignStmt(MadLangParser.AssignStmtContext ctx);
	/**
	 * Visit a parse tree produced by the {@code exprStmt}
	 * labeled alternative in {@link MadLangParser#statement}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExprStmt(MadLangParser.ExprStmtContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passAndExpr}
	 * labeled alternative in {@link MadLangParser#expr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassAndExpr(MadLangParser.PassAndExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code orExpr}
	 * labeled alternative in {@link MadLangParser#expr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitOrExpr(MadLangParser.OrExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code andExprRule}
	 * labeled alternative in {@link MadLangParser#andExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAndExprRule(MadLangParser.AndExprRuleContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passEqExpr}
	 * labeled alternative in {@link MadLangParser#andExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassEqExpr(MadLangParser.PassEqExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code eqExprRule}
	 * labeled alternative in {@link MadLangParser#eqExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEqExprRule(MadLangParser.EqExprRuleContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passRelExpr}
	 * labeled alternative in {@link MadLangParser#eqExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassRelExpr(MadLangParser.PassRelExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code relExprRule}
	 * labeled alternative in {@link MadLangParser#relExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRelExprRule(MadLangParser.RelExprRuleContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passAddExpr}
	 * labeled alternative in {@link MadLangParser#relExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassAddExpr(MadLangParser.PassAddExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passMulExpr}
	 * labeled alternative in {@link MadLangParser#addExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassMulExpr(MadLangParser.PassMulExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code addExprRule}
	 * labeled alternative in {@link MadLangParser#addExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAddExprRule(MadLangParser.AddExprRuleContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passUnaryExpr}
	 * labeled alternative in {@link MadLangParser#mulExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassUnaryExpr(MadLangParser.PassUnaryExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code mulExprRule}
	 * labeled alternative in {@link MadLangParser#mulExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMulExprRule(MadLangParser.MulExprRuleContext ctx);
	/**
	 * Visit a parse tree produced by the {@code notExpr}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNotExpr(MadLangParser.NotExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code negExpr}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNegExpr(MadLangParser.NegExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code passPrimary}
	 * labeled alternative in {@link MadLangParser#unaryExpr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassPrimary(MadLangParser.PassPrimaryContext ctx);
	/**
	 * Visit a parse tree produced by the {@code intLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitIntLit(MadLangParser.IntLitContext ctx);
	/**
	 * Visit a parse tree produced by the {@code trueLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTrueLit(MadLangParser.TrueLitContext ctx);
	/**
	 * Visit a parse tree produced by the {@code falseLit}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFalseLit(MadLangParser.FalseLitContext ctx);
	/**
	 * Visit a parse tree produced by the {@code outputExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitOutputExpr(MadLangParser.OutputExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code inputExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInputExpr(MadLangParser.InputExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code callExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCallExpr(MadLangParser.CallExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code varExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVarExpr(MadLangParser.VarExprContext ctx);
	/**
	 * Visit a parse tree produced by the {@code groupExpr}
	 * labeled alternative in {@link MadLangParser#primary}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitGroupExpr(MadLangParser.GroupExprContext ctx);
	/**
	 * Visit a parse tree produced by {@link MadLangParser#argList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArgList(MadLangParser.ArgListContext ctx);
}