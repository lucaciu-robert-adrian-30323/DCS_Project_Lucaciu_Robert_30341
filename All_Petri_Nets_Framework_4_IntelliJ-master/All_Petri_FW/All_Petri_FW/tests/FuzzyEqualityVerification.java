import DataOnly.Fuzzy;
import DataOnly.FuzzyVector;
import DataObjects.DataFuzzy;
import Interfaces.PetriObject;
import java.io.*;
import java.util.HashSet;

public class FuzzyEqualityVerification {
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        Fuzzy a = new Fuzzy(0F), b = new Fuzzy(0F);
        check(a.equals(b) && b.equals(a), "Same value and memberships must match");
        check(a.hashCode() == b.hashCode(), "Equal fuzzy hash codes");
        check(!a.equals(new Fuzzy(1F)), "Different numeric values");
        check(!a.equals(null) && !a.equals("0"), "Unsupported types");
        FuzzyVector different = new FuzzyVector(1F,0F,0F,0F,0F);
        b.Vector = different;
        check(!a.equals(b), "Same numeric value with different vector must differ");
        check(!a.Vector.equals(different), "Different memberships must differ");
        check(a.Vector.equals(new FuzzyVector(0F,0F,1F,0F,0F)), "Matching memberships");
        check(!a.Vector.equals(null) && !a.Vector.equals(a), "Vector type checks");
        Fuzzy changedValue = new Fuzzy(1F);
        changedValue.Vector = a.Vector;
        check(!a.equals(changedValue), "Same vector with different number must differ");
        DataFuzzy first = new DataFuzzy(), second = new DataFuzzy();
        first.SetName("first"); second.SetName("second");
        first.SetValue(a); second.SetValue(new Fuzzy(0F));
        PetriObject object = first;
        check(object.equals(second) && second.equals(object), "DataFuzzy compares contents, not place names");
        check(first.hashCode() == second.hashCode(), "Equal wrapper hash codes");
        HashSet<DataFuzzy> set = new HashSet<>(); set.add(first);
        check(set.contains(second), "Hash lookup for equal wrappers");
        second.SetValue(b);
        check(!first.equals(second), "Wrapper must compare vectors too");
        check(!first.equals(null) && !first.equals(a), "Wrapper type checks");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) { output.writeObject(first); }
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            DataFuzzy copy = (DataFuzzy) input.readObject();
            check(first.equals(copy) && first.hashCode() == copy.hashCode(), "Equality after serialization");
        }
        System.out.println("PASS: professor equality correction, differing vectors/values, wrapper contents, hash codes and serialization.");
    }
}
