package egps.module.ncov.calculator.selection;

public class SelectionCoefficient {
	
	public static double calculatRelativeFitness(double pt,double qt,double p0,double q0,double t) {
		
		return Math.log(pt * q0 / qt / p0) / t;
	}

}
