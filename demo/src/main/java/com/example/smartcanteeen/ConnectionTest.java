package com.example.smartcanteeen;
import java.sql.Connection;
import java.sql.SQLException;

// NOTE: Update the import below if your DBConnection class is in a different package!
// Example: If your package is com.example.smartcanteeen.db, change the line below.


public class ConnectionTest {

    public static void main(String[] args) {
        System.out.println("--- Starting Database Connection Test ---");
        
        // Attempt to establish a connection using the getConnection() method
        try (Connection conn = DBConnection.getConnection()) {
            
            // If the code reaches here, the connection was successful.
            if (conn != null) {
                System.out.println("\n✅ SUCCESS: Connection to SmartMessManagDB established!");
                System.out.println("   Database URL: " + conn.getMetaData().getURL());
                System.out.println("   Driver: " + conn.getMetaData().getDriverName());
            } else {
                // This path is unlikely if the code runs, but is good practice.
                System.out.println("\n⚠️ WARNING: Connection attempt returned null.");
            }
            
        } catch (SQLException e) {
            // If any error occurs during connection (wrong password, server down, etc.)
            System.err.println("\n❌ FAILED: Could not establish a connection!");
            System.err.println("   Error Message: " + e.getMessage());
            System.err.println("   SQL State: " + e.getSQLState());
            
            // Common troubleshooting hints
            if (e.getSQLState() != null && e.getSQLState().startsWith("08")) {
                System.err.println("\n💡 HINT: Check if the MySQL server is running, the port (3306) is correct, and the database name is correct.");
            } else if (e.getMessage() != null && e.getMessage().contains("Access denied")) {
                System.err.println("\n💡 HINT: Check the username and password in DBConnection.java.");
            }
            e.printStackTrace();
        } finally {
            System.out.println("\n--- Connection Test Complete ---");
        }
    }
}