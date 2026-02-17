package cit444;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
        "jdbc:oracle:thin:@kysy0tnbzvhgf1h9_high?TNS_ADMIN=/Users/randylane/Documents/Wallet_KYSY0TNBZVHGF1H9";

    private static final String USER = "ADMIN";             
    private static final String PASSWORD = "Boilerup2627?";  

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}