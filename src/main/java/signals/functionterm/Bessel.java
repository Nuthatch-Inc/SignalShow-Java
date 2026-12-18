package signals.functionterm;

/**
 * Utility class for creating bessel functions
 * @author Juliet
 *
 */
public class Bessel {

    /** Integer order and nonnegative argument, as used by the SignalShow generator. */
    static double nonnegativeJn(int n, double x) {
        if (n == 0) return J0(x);
        if (n == 1) return J1(x);
        if (x == 0) return 0;
        // For x <= n/4, the absolute series is bounded by
        // (x/2)^n / n! * exp(x²/(4(n+1))) <= (exp(1+1/64)/8)^n.
        // At n >= 1024 this rounds to zero, avoiding a long backward recurrence.
        if (n >= 1024 && x <= n / 4.0) return 0;
        // Direct series converges rapidly here; recurrence would amplify roundoff near the center.
        if (x < 1) {
            double term = 1;
            for (int k = 1; k <= n; k++) {
                term *= x / (2 * k);
                if (term == 0) return 0;
            }
            double sum = term;
            for (int k = 1; k <= 16; k++) {
                term *= -x * x / (4.0 * k * (n + k));
                sum += term;
                if (Math.abs(term) <= Math.ulp(sum)) break;
            }
            return sum;
        }
        if (x > n) {
            double previous = J0(x), current = J1(x);
            for (int k = 1; k < n; k++) {
                double next = 2 * k / x * current - previous;
                previous = current;
                current = next;
            }
            return current;
        }
        // Miller backward recurrence, normalized with J0 + 2*(J2 + J4 + ...) = 1.
        // As in Chirplet's besselJn, rescale the selected order and the sum together.
        int start = 2 * (int)Math.ceil((n + Math.sqrt(40.0 * n) + 10) / 2);
        double next = 0, current = 1, selected = 0, evenSum = 0;
        for (int k = start; k >= 1; k--) {
            double previous = 2 * k / x * current - next;
            next = current;
            current = previous;
            if (Math.abs(current) > 1e100) {
                current *= 1e-100;
                next *= 1e-100;
                selected *= 1e-100;
                evenSum *= 1e-100;
            }
            if (k == n) selected = next;
            if (k % 2 == 1) evenSum += current;
        }
        return selected / (2 * evenSum - current);
    }

	/**
	 * FUNCTION J0 (x)   'Jon Smith, Scientific Analysis on the  Pocket Calculator, p.131
	 * @param x take the J0 bessel function of this value. 
	 */
	public static double J0( double x ) { 
		
		double J0 = 0; 
		
		if( x >= 3 ) { //Bessel function for x >= 3
			
			double x1 = (3 / x);
			double x2 = x1 * x1;
			double x3 = x2 * x1;
			double X4 = x2 * x2;
			double X5 = x3 * x2;
			double X6 = x3 * x3;
			
			double B0 = .797885;
			double b1 = -7.7E-07;
			double B2 = -.0055274;
			double B3 = -9.1024E-05;
			double B4 = 1.37237E-03;
			double B5 = -7.2805E-04;
			double B6 = 1.4476E-04;
			double F2 = B0 + b1 * x1 + B2 * x2 + B3 * x3 + B4 * X4 + B5 * X5 + B6 * X6;
		
			double T0 = -.7853982;
			double T1 = -.041664;
			double T2 = -3.954E-05;
			double T3 = 2.62573E-03;
			double T4 = -5.4125E-04;
			double T5 = -2.9333E-04;
			double T6 = 1.3558E-04;
			double alpha = x + T0 + T1 * x1 + T2 * x2 + T3 * x3 + T4 * X4 + T5 * X5 + T6 * X6;
		   
			J0 = F2 * Math.cos(alpha) / Math.sqrt(x);
			
			
		} else { //Bessel function for -3 <= x <= 3(X/3)^2
			
			double x2 = x * x / 9;                  
			double X4 = x2 * x2;
			double X6 = X4 * x2;
			double X8 = X4 * X4;
			double X10 = X8 * x2;
			double X12 = X6 * X6;

			double B0 = 1;
			double B2 = -2.249999;
			double B4 = 1.265621;
			double B6 = -.316387;
			double B8 = .044448;
			double B10 = -.0039444;
			double B12 = .00021;

			J0 = (B0 + B2 * x2 + B4 * X4 + B6 * X6 + B8 * X8 + B10 * X10 + B12 * X12);
		
		}
		
		return J0;
		
	}  
	
	/**
	 * 
	 * @param x take the J1 bessel function of this value. 
	 * @return
	 */
	public static double J1( double x ) { 
		
		double J1 = 0; 
		
		if( x >= 3 ) { //Bessel function for x >= 3
			
			double x1 = (3 / x);
			double x2 = x1 * x1;
			double x3 = x2 * x1;
			double X4 = x3 * x1;
			double X5 = X4 * x1;
			double X6 = X5 * x1;

			double B0 = .7978846;
			double b1 = 1.56E-06;
			double B2 = .0165967;
			double B3 = 1.7105E-04;
			double B4 = -2.49511E-03;
			double B5 = 1.13653E-03;
			double B6 = -2.0033E-04;
			double F2 = B0 + b1 * x1 + B2 * x2 + B3 * x3 + B4 * X4 + B5 * X5 + B6 * X6;
			
			double T0 = -2.356195;
			double T1 = .124996;
			double T2 = .0000565;
			double T3 = -.006379;
			double T4 = 7.4348E-04;
			double T5 = 7.9824E-04;
			double T6 = -2.9166E-04;
			double alpha = x + T0 + T1 * x1 + T2 * x2 + T3 * x3 + T4 * X4 + T5 * X5 + T6 * X6;
			
			J1 = (F2 * Math.cos(alpha)) / Math.sqrt(x);
			
		} else { //Bessel function for -3 <= x <= 3(X/3)^2
			
			 double x2 = x * x / 9;                  
			 double X4 = x2 * x2;
			 double X6 = X4 * x2;
			 double X8 = X4 * X4;
			 double X10 = X8 * x2;
			 double X12 = X8 * X4;

			 double B0 = .5;
			 double B2 = -.5624998;
			 double B4 = .2109357;
			 double B6 = -.0395429;
			 double B8 = .0044332;
			 double B10 = -3.1761E-04;
			 double B12 = 1.109E-05;

			J1 = x * (B0 + B2 * x2 + B4 * X4 + B6 * X6 + B8 * X8 + B10 * X10 + B12 * X12);
			
		}
		
		return J1;
		
	} 

}
