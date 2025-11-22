package ph.cloudkitchen.customer.dao;

public class CustomerAddress {
    private int addressId;
    private int customerId;
    private String houseNoStreet;
    private String barangay;
    private String city;
    private String province;
    private String zipcode;

    public CustomerAddress(int addressId, int customerId, String houseNoStreet, String barangay,
                           String city, String province, String zipcode) {
        this.addressId = addressId;
        this.customerId = customerId;
        this.houseNoStreet = houseNoStreet;
        this.barangay = barangay;
        this.city = city;
        this.province = province;
        this.zipcode = zipcode;
    }

    // -------------------- Getters --------------------
    public int getAddressId() { return addressId; }
    public int getCustomerId() { return customerId; }
    public String getHouseNoStreet() { return houseNoStreet; }
    public String getBarangay() { return barangay; }
    public String getCity() { return city; }
    public String getProvince() { return province; }
    public String getZipcode() { return zipcode; }

    @Override
    public String toString() {
        return houseNoStreet + ", " + (barangay != null ? barangay + ", " : "") + city + ", " + province + " " + zipcode;
    }
}
