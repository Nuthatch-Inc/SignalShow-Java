package signals.core;

import java.util.ArrayDeque;
import java.util.Stack;


/**
 * Given an infix expression for a linear combination of functions, 
 * Computes the order of operations to compute the linear combinations
 * (in postfix notation)
 * 
 * INPUT FORMAT: string of tokens
 * Token: 0 = end of list; Input Priority = -1. Stack Priority = -1
 * Token: 1 = next function term; Input Priority = 3. Stack Priority = 3
 * Token: 2 = +; Input Priority = 1. Stack Priority = 1
 * Token: 3 = -; Input Priority = 1. Stack Priority = 1
 * Token: 4 = *; Input Priority = 2. Stack Priority = 2
 * Token: 5 = (; Input Priority = 3. Stack Priority = 0
 * Token: 6 = ); Input Priority = 0. Stack Priority = 3
 * 
 * @author Juliet
 *
 */
public class CombineTermsRule {

	public static final int END_OF_LIST = 0;
	public static final int FUNCTION_TERM = 1; 
	public static final int ADD = 2; 
	public static final int SUBTRACT = 3; 
	public static final int MULTIPLY = 4; 
	public static final int LEFT_PAREN = 5; 
	public static final int RIGHT_PAREN = 6;

	//lookup tables for input and stack priorities
	public static final int[] input_priority = { -1, 3, 1, 1, 2, 3, 0 };
	public static final int[] stack_priority = { -1, 3, 1, 1, 2, 0, 3 };

	//rule in infix notation
	protected int[] infix_rule; 

	//rule in postfix notation 
	protected int[] postfix_rule;

	protected int postfix_rule_length;
	private final ExpressionSyntax syntax;

	String problem(int supplied) {
		if (syntax.problem() != null) return syntax.problem();
		return syntax.complete(supplied) ? null : "The number of terms does not match the expression.";
	}

	public static CombineTermsRule getDefaultRule() {

		int[] infix = {FUNCTION_TERM}; 
		return new CombineTermsRule( infix ); 
	}

	public CombineTermsRule( int[] infix ) {

		infix_rule = infix;
		syntax = ExpressionSyntax.inspect(infix, null);
		if (syntax.problem() != null) return;

		//use Dijkstra's double priority algorithm to convert from
		//infix notation to postfix notation
		//algorithm from http://www.faqts.com/knowledge_base/view.phtml/aid/26070/fid/585

		//length of infix notation expression
		int infix_length = infix.length; 

		//array of signals.operation codes (either + or *) that has length less than or equal to length of infix expression
		postfix_rule = new int[infix_length];

		//stack is used in conversion process
		Stack<Integer> stack = new Stack<Integer>();

		//index of the postfix expression
		int postfixIndex = 0;

		//push a token signifying the end of the list on the stack
		stack.push(END_OF_LIST);

		//for each token in the infix expression
		for( int infixIndex = 0; infixIndex < infix_length; infixIndex++ ) {

			//read next token from the infix expression
			int token = infix[infixIndex];

			//remove all the items on the stack that have a stack priority greater than or equal to the 
			//input priority of this token. If these removed tokens are + or *, add them to the postfix rule.
			while( input_priority[token] <= stack_priority[stack.peek()] ) { 

				int removed_token = stack.pop();
				// A closing parenthesis finishes only its matching group.
				if (removed_token == LEFT_PAREN) break;
				if( (removed_token != LEFT_PAREN) && (removed_token != RIGHT_PAREN) ) {

					postfix_rule[postfixIndex] = removed_token; 
					postfixIndex++;

				}

			} //endwhile

			// Parentheses delimit groups; a closing one is never an operator.
			if (token != RIGHT_PAREN) stack.push(token);

		}//endfor

		//read the rest of the items off of the stack.  If these removed tokens are not parens, add them to the postfix rule.
		int removed_token = stack.pop();

		while( removed_token != 0 ) { //while there is not more in the stack 

			if( (removed_token != LEFT_PAREN) && (removed_token != RIGHT_PAREN) ) { 

				postfix_rule[postfixIndex] = removed_token; 
				postfixIndex++;
			}
			removed_token = stack.pop();
		}

		//the number of elements in the postfix rule = length of infix rule - number of parentheses 
		postfix_rule_length = postfixIndex;

		
	}

	public String getEquation( String[] termEquations ) {

		StringBuilder equation = new StringBuilder(); 
		int termIndex = 0; 

		//combine all the term equations with the operator symbols
		for( int i = 0; i < infix_rule.length; i++ ) {

			switch( infix_rule[i] ) {

			case FUNCTION_TERM: 
				equation.append(termEquations[termIndex]);
				termIndex++; 
				break; 
			case ADD: 
				equation.append(" + "); 
				break; 
			case SUBTRACT:
				equation.append(" \u2212 ");
				break;
			case MULTIPLY: 
				equation.append( " \u00D7 " );
				break; 
			case LEFT_PAREN: 
				equation.append("("); 
				break; 
			case RIGHT_PAREN: 
				equation.append(")"); 
				break; 

			}

		}

		return equation.toString(); 
	}


    private record Samples(double[] values, boolean owned) {}

    /** Evaluate the expression without modifying sample arrays that terms may reuse. */
    public double[] combine(double[][] terms, int dimension) {
        if (postfix_rule_length == 1 && postfix_rule[0] == FUNCTION_TERM)
            return terms[0]; // No arithmetic or buffer allocation for a single term.

        ArrayDeque<Samples> stack = new ArrayDeque<>();
        int index = 0;
        for (int i = 0; i < postfix_rule_length; i++) {
            int token = postfix_rule[i];
            if (token == FUNCTION_TERM) {
                stack.push(new Samples(terms[index++], false));
                continue;
            }
            if (stack.size() < 2) return Zeros.zeros(dimension);
            Samples right = stack.pop(), left = stack.pop();
            if (token == MULTIPLY && Zeros.isZero(right.values)) {
                stack.push(right);
                continue;
            }
            // Only our own intermediate results are writable. Reuse one when
            // available so extending a chain does not allocate another image.
            Samples out = left.owned ? left : right.owned ? right : new Samples(new double[dimension], true);
            double[] a = left.values, b = right.values, dest = out.values;
            switch (token) {
            case ADD:
                for (int k = 0; k < dimension; k++) dest[k] = a[k] + b[k];
                break;
            case SUBTRACT:
                for (int k = 0; k < dimension; k++) dest[k] = a[k] - b[k];
                break;
            case MULTIPLY:
                for (int k = 0; k < dimension; k++) dest[k] = a[k] * b[k];
                break;
            default:
                return Zeros.zeros(dimension);
            }
            stack.push(out);
        }
        return stack.size() == 1 ? stack.pop().values : Zeros.zeros(dimension);
    }

	/**
	 * @return the infix_rule
	 */
	public int[] getInfix() {
		return infix_rule;
	}

}
