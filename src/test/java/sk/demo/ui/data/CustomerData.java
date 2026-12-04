package sk.demo.ui.data;

/** OFBiz customer. Use {@link #random()} and override only what the test cares about. */
public record CustomerData(String firstName, String lastName, String address, String city, String postalCode,
                           String countryGeoId, String email, String username, String password) {

    public static Builder random() {
        String u = TestData.unique();
        return new Builder()
                .firstName("Matej")
                .lastName("Tester" + u)
                .address("Hlavná 1")
                .city("Bratislava")
                .postalCode("81101")
                .countryGeoId("SVK")
                .email("qa" + u + "@example.com")
                .username("qa" + u)
                .password("Secret" + u);
    }

    public String fullName() { return firstName + " " + lastName; }

    public static final class Builder {
        private String firstName, lastName, address, city, postalCode, countryGeoId, email, username, password;
        public Builder firstName(String v) { firstName = v; return this; }
        public Builder lastName(String v) { lastName = v; return this; }
        public Builder address(String v) { address = v; return this; }
        public Builder city(String v) { city = v; return this; }
        public Builder postalCode(String v) { postalCode = v; return this; }
        public Builder countryGeoId(String v) { countryGeoId = v; return this; }
        public Builder email(String v) { email = v; return this; }
        public Builder username(String v) { username = v; return this; }
        public Builder password(String v) { password = v; return this; }
        public CustomerData build() {
            return new CustomerData(firstName, lastName, address, city, postalCode, countryGeoId, email, username, password);
        }
    }
}
