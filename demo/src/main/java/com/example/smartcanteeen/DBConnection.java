package com.example.smartcanteeen;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // !! IMPORTANT: UPDATE YOUR MYSQL USERNAME AND PASSWORD !!
    private static final String URL = "jdbc:mysql://localhost:3306/SmartCanteen";
    private static final String USER = "root"; 
    private static final String PASSWORD = "Gokul@2005";

    /**
     * Establishes and returns a connection to the database.
     * @return A database Connection object.
     * @throws SQLException if a database access error occurs.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
