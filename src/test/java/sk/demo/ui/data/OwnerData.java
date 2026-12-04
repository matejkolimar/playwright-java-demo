package sk.demo.ui.data;

/** PetClinic owner. Use {@link #random()} and override only what the test cares about. */
public record OwnerData(String firstName, String lastName, String address, String city, String telephone) {

    public static OwnerData random() {
        return new OwnerData("Matej", "Kolimar" + TestData.unique(), "Hlavná 1", "Bratislava", "0900123456");
    }

    public OwnerData withLastName(String v) { return new OwnerData(firstName, v, address, city, telephone); }
    public OwnerData withTelephone(String v) { return new OwnerData(firstName, lastName, address, city, v); }
    public OwnerData withFirstName(String v) { return new OwnerData(v, lastName, address, city, telephone); }
}
