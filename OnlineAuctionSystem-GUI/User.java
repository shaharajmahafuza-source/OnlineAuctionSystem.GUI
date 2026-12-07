public class User {
    private String username;
    private String password;
    private String role;
    private String email;

    public User(String username, String password, String role) {
        this(username, password, role, "");
    }

    public User(String username, String password, String role, String email) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.email = email == null ? "" : email;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
    public String getEmail() { return email; }

    // File format: username,password,role,email
    public String toFileLine() {
        return username + "," + password + "," + role + "," + email;
    }
}
