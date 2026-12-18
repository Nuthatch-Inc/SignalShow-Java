package signals.core;

import java.util.List;

/**
 * Check an infix expression before evaluating or saving it. A part can
 * be empty (the unused channel of a signal). A calculation needs an input.
 */
record ExpressionSyntax(int inputs, String problem) {
    static ExpressionSyntax inspect(int[] tokens, List<Operation> operations) {
        boolean calculation = operations != null;
        int left = calculation ? CombineOpsRule.LEFT_PAREN : CombineTermsRule.LEFT_PAREN;
        int depth = 0, inputs = 0, operation = 0;
        boolean operand = false;
        for (int token : tokens) {
            if (token == 1 || token == left) {
                if (operand) return new ExpressionSyntax(inputs, "Insert an operation between the inputs.");
                if (token == left) depth++;
                else {
                    inputs++;
                    operand = true;
                }
            } else if (token == left + 1) {
                if (depth == 0) return new ExpressionSyntax(inputs, "Remove the extra closing parenthesis or add an opening one.");
                if (!operand) return new ExpressionSyntax(inputs, "Add an input before the closing parenthesis.");
                depth--;
            } else {
                if (token < 2 || token >= left)
                    return new ExpressionSyntax(inputs, "Choose an operation.");
                boolean unary = calculation && token >= CombineOpsRule.UNARY_OP_TIER_1;
                if (calculation && (operation >= operations.size()
                        || (operations.get(operation++) instanceof UnaryOperation) != unary))
                    return new ExpressionSyntax(inputs, "Check the selected operation.");
                // Prefix and postfix unary operations both retain the current operand state.
                if (!unary) {
                    if (!operand) return new ExpressionSyntax(inputs, "Add an input before the binary operation.");
                    operand = false;
                }
            }
        }
        if (calculation && operation != operations.size())
            return new ExpressionSyntax(inputs, "Check the selected operations.");
        if (!operand && (calculation || tokens.length != 0))
            return new ExpressionSyntax(inputs, "Add an input to finish the expression.");
        if (depth > 0) return new ExpressionSyntax(inputs, "Add a closing parenthesis to finish the group.");
        return new ExpressionSyntax(inputs, null);
    }

    boolean complete(int supplied) { return problem == null && supplied == inputs; }
}
