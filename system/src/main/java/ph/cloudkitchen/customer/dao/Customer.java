package ph.cloudkitchen.customer.dao;

public class Customer {
    private int customerId;
    private String firstName;
    private String lastName;
    private String email;
    private String contactNumber;
    private String status;
    private String houseNoStreet;
    private String barangay;
    private String city;
    private String province;
    private String zipcode;
    private int loyaltyPoints;
    private String loyaltyTier;
    private int rewardsClaimed;

    // -------------------- CONSTRUCTOR --------------------
    public Customer(int customerId, String firstName, String lastName, String email, String contactNumber,
                    String status, String houseNoStreet, String barangay, String city, String province,
                    String zipcode, int loyaltyPoints, String loyaltyTier, int rewardsClaimed) {
        this.customerId = customerId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.contactNumber = contactNumber;
        this.status = status;
        this.houseNoStreet = houseNoStreet;
        this.barangay = barangay;
        this.city = city;
        this.province = province;
        this.zipcode = zipcode;
        this.loyaltyPoints = loyaltyPoints;
        this.loyaltyTier = loyaltyTier;
        this.rewardsClaimed = rewardsClaimed;
    }

    // -------------------- GETTERS --------------------
    public int getCustomerId() { return customerId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getContactNumber() { return contactNumber; }
    public String getStatus() { return status; }
    public String getHouseNoStreet() { return houseNoStreet; }
    public String getBarangay() { return barangay; }
    public String getCity() { return city; }
    public String getProvince() { return province; }
    public String getZipcode() { return zipcode; }
    public int getLoyaltyPoints() { return loyaltyPoints; }
    public String getLoyaltyTier() { return loyaltyTier; }
    public int getRewardsClaimed() { return rewardsClaimed; }

    // convenience full name used by CustomerDashboard
    public String getFullName() {
        String f = (firstName == null) ? "" : firstName.trim();
        String l = (lastName == null) ? "" : lastName.trim();
        if (f.isEmpty() && l.isEmpty()) return "";
        if (f.isEmpty()) return l;
        if (l.isEmpty()) return f;
        return f + " " + l;
    }

    // -------------------- SETTERS (optional) --------------------
    public void setLoyaltyPoints(int loyaltyPoints) { this.loyaltyPoints = loyaltyPoints; }
    public void setRewardsClaimed(int rewardsClaimed) { this.rewardsClaimed = rewardsClaimed; }
    public void setLoyaltyTier(String loyaltyTier) { this.loyaltyTier = loyaltyTier; }
}
