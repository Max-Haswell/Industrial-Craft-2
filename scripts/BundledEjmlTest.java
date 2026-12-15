import org.ejml.data.DenseMatrix64F;
import org.ejml.factory.LinearSolverFactory;
import org.ejml.interfaces.linsol.LinearSolver;

/** Exercises IC2's EJML solver from a single release jar, without an external EJML jar. */
public final class BundledEjmlTest {
    public static void main(String[] args) {
        DenseMatrix64F a = new DenseMatrix64F(2, 2, true, 2, 1, 1, 3);
        DenseMatrix64F b = new DenseMatrix64F(2, 1, true, 5, 7);
        DenseMatrix64F x = new DenseMatrix64F(2, 1);
        LinearSolver<DenseMatrix64F> solver = LinearSolverFactory.symmPosDef(2);
        if (!solver.setA(a)) throw new AssertionError("matrix decomposition failed");
        solver.solve(b, x);
        if (Math.abs(x.get(0, 0) - 1.6) > 1e-9 || Math.abs(x.get(1, 0) - 1.8) > 1e-9)
            throw new AssertionError("incorrect solution: " + x);
        System.out.println("EJML solver OK: " + DenseMatrix64F.class.getProtectionDomain().getCodeSource().getLocation());
    }
}
