package com.example.smartcanteeen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import com.github.sarxos.webcam.WebcamResolution;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

public class SmartMessUI extends JFrame {

    private final JLabel studentNameLabel;
    private final JLabel rollNumberLabel;
    private final JLabel statusMessageLabel;

    private final JButton breakfastButton;
    private final JButton lunchButton;
    private final JButton snacksButton;
    private final JButton reportButton;

    private Webcam webcam;
    private Thread captureThread;
    private String currentScannedBarcode = "";
    private final MultiFormatReader reader;

    private static final Map<DecodeHintType, ?> HINTS = Collections.singletonMap(
        DecodeHintType.POSSIBLE_FORMATS,
        EnumSet.of(BarcodeFormat.CODE_128, BarcodeFormat.QR_CODE, BarcodeFormat.CODE_39)
    );

    public SmartMessUI() {
        setTitle("Smart Mess Management System");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(15, 15));
        

        reader = new MultiFormatReader();
        reader.setHints(HINTS);

        // --- Top Info Panel ---
        JPanel infoPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        infoPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        infoPanel.setBackground(new Color(245, 247, 250));

        statusMessageLabel = new JLabel("STATUS: Initializing System...", SwingConstants.CENTER);
        statusMessageLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        statusMessageLabel.setForeground(new Color(30, 90, 160));

        studentNameLabel = new JLabel("Name: ---", SwingConstants.CENTER);
        studentNameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        rollNumberLabel = new JLabel("Roll No: ---", SwingConstants.CENTER);
        rollNumberLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        infoPanel.add(statusMessageLabel);
        infoPanel.add(studentNameLabel);
        infoPanel.add(rollNumberLabel);
        add(infoPanel, BorderLayout.NORTH);

        // --- Camera Panel ---
        JPanel cameraContainer = new JPanel(new BorderLayout());
        cameraContainer.setBorder(new EmptyBorder(15, 15, 15, 15));
        cameraContainer.setBackground(Color.WHITE);

        try {
            webcam = Webcam.getDefault();
            if (webcam != null) {
                webcam.setViewSize(WebcamResolution.VGA.getSize());
                WebcamPanel webcamPanel = new WebcamPanel(webcam);
                webcamPanel.setMirrored(true);
                webcamPanel.setFPSDisplayed(false);
                webcamPanel.setBorder(new LineBorder(new Color(180, 180, 180), 2, true));
                cameraContainer.add(webcamPanel, BorderLayout.CENTER);
            } else {
                cameraContainer.add(new JLabel("No Webcam Detected", SwingConstants.CENTER), BorderLayout.CENTER);
            }
        } catch (Exception e) {
            cameraContainer.add(new JLabel("Webcam Initialization Failed", SwingConstants.CENTER), BorderLayout.CENTER);
        }
        add(cameraContainer, BorderLayout.CENTER);

        // --- Button Panel ---
        JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 15, 15));
        buttonPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        buttonPanel.setBackground(new Color(245, 247, 250));

        breakfastButton = createStyledButton("🍳 Breakfast Check-in", new Color(100, 170, 255));
        lunchButton = createStyledButton("🍛 Lunch Check-in", new Color(255, 200, 100));
        snacksButton = createStyledButton("🍩 Snacks Check-in", new Color(255, 145, 120));
        reportButton = createStyledButton("📊 Daily Report", new Color(120, 210, 140));

        setMealButtonsEnabled(false);

        buttonPanel.add(breakfastButton);
        buttonPanel.add(lunchButton);
        buttonPanel.add(snacksButton);
        buttonPanel.add(reportButton);

        add(buttonPanel, BorderLayout.EAST);

        // --- Final Setup ---
        addListeners();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        if (webcam != null) {
            startScanningThread();
            statusMessageLabel.setText("STATUS: Camera Ready. Present ID Card.");
        } else {
            statusMessageLabel.setText("STATUS: ERROR - No Camera Found.");
            statusMessageLabel.setForeground(Color.RED);
        }
    }

    // --- Helper to create styled buttons ---
    private JButton createStyledButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btn.setFocusPainted(false);
        btn.setBackground(color);
        btn.setForeground(Color.BLACK);
        btn.setBorder(new EmptyBorder(10, 15, 10, 15));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(color.darker(), 1, true),
            new EmptyBorder(8, 10, 8, 10)
        ));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(color.darker());
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(color);
            }
        });
        return btn;
    }

    // --- Sound Function ---
    private void playSound(String fileName) {
        new Thread(() -> {
            try {
                File soundFile = new File("sounds/" + fileName);
                if (!soundFile.exists()) {
                    System.err.println("Sound file not found: " + soundFile.getAbsolutePath());
                    return;
                }
                AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(soundFile);
                Clip clip = AudioSystem.getClip();
                clip.open(audioInputStream);
                clip.start();
            } catch (Exception e) {
                System.err.println("Error playing sound: " + e.getMessage());
            }
        }).start();
    }

    // --- Barcode Scanning Thread ---
    private void startScanningThread() {
        captureThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted() && webcam.isOpen()) {
                BufferedImage image = webcam.getImage();
                if (image != null) {
                    try {
                        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
                        Result result = reader.decode(bitmap);
                        if (result != null) {
                            String barcodeData = result.getText();
                            if (!barcodeData.equals(currentScannedBarcode)) {
                                playSound("beep.wav");
                                SwingUtilities.invokeLater(() -> handleSuccessfulScan(barcodeData));
                            }
                        }
                    } catch (NotFoundException ignore) {
                    } catch (Exception e) {
                        System.err.println("Scan Error: " + e.getMessage());
                    }
                }
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        });
        captureThread.start();
    }

    private void handleSuccessfulScan(String barcode) {
        currentScannedBarcode = barcode;
        lookupStudent(barcode);
    }

    private void addListeners() {
        breakfastButton.addActionListener(e -> checkInMeal("Breakfast"));
        lunchButton.addActionListener(e -> checkInMeal("Lunch"));
        snacksButton.addActionListener(e -> checkInMeal("Snacks"));
        reportButton.addActionListener(e -> showDailyReport());
    }

    private void setMealButtonsEnabled(boolean enabled) {
        breakfastButton.setEnabled(enabled);
        lunchButton.setEnabled(enabled);
        snacksButton.setEnabled(enabled);
    }

    // --- DB Operations ---
    private void lookupStudent(String barcode) {
        resetUILabelsAndButtons();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT student_id, student_name, roll_number FROM Students WHERE barcode_data = ?")) {

            stmt.setString(1, barcode);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    studentNameLabel.setText("Name: " + rs.getString("student_name"));
                    rollNumberLabel.setText("Roll No: " + rs.getString("roll_number"));
                    statusMessageLabel.setText("STATUS: Student Found. Ready for Check-in.");
                    statusMessageLabel.setForeground(new Color(0, 120, 0));
                    setMealButtonsEnabled(true);
                } else {
                    statusMessageLabel.setText("STATUS: Student not registered with canteen");
                    statusMessageLabel.setForeground(Color.RED);
                    currentScannedBarcode = "";
                }
            }
        } catch (SQLException ex) {
            statusMessageLabel.setText("STATUS: Database Error!");
            statusMessageLabel.setForeground(Color.RED);
            ex.printStackTrace();
        }
    }

    private void checkInMeal(String mealType) {
        if (currentScannedBarcode.isEmpty() || rollNumberLabel.getText().contains("---")) {
            statusMessageLabel.setText("STATUS: Scan ID card first.");
            statusMessageLabel.setForeground(Color.RED);
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            int studentId;
            try (PreparedStatement idStmt = conn.prepareStatement("SELECT student_id FROM Students WHERE barcode_data=?")) {
                idStmt.setString(1, currentScannedBarcode);
                ResultSet idRs = idStmt.executeQuery();
                if (!idRs.next()) return;
                studentId = idRs.getInt("student_id");
            }

            try (PreparedStatement checkStmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM Meal_Attendance WHERE student_id=? AND meal_type=? AND meal_date=CURDATE()")) {
                checkStmt.setInt(1, studentId);
                checkStmt.setString(2, mealType.toUpperCase());
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    playSound("alarm.wav");
                    statusMessageLabel.setText("🚫 Already Checked-in for " + mealType);
                    statusMessageLabel.setForeground(Color.RED);
                    delayReset(3000);
                    return;
                }
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(
                    "INSERT INTO Meal_Attendance (student_id, meal_type, meal_date, timestamp) VALUES (?, ?, CURDATE(), NOW())")) {
                insertStmt.setInt(1, studentId);
                insertStmt.setString(2, mealType.toUpperCase());
                insertStmt.executeUpdate();
                playSound("success.wav");
                statusMessageLabel.setText("✅ Check-in Successful for " + mealType);
                statusMessageLabel.setForeground(new Color(0, 150, 0));
            }

        } catch (SQLException e) {
            statusMessageLabel.setText("STATUS: Database Error!");
            statusMessageLabel.setForeground(Color.RED);
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(this::resetSystemForNextScan);
    }

    private void delayReset(int delayMillis) {
        Timer timer = new Timer(delayMillis, e -> {
            ((Timer) e.getSource()).stop();
            resetSystemForNextScan();
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void showDailyReport() {
        String sql = "SELECT meal_type, COUNT(*) AS count FROM Meal_Attendance WHERE meal_date = CURDATE() GROUP BY meal_type";
        StringBuilder report = new StringBuilder("🍽 Daily Meal Report (" + java.time.LocalDate.now() + ")\n\n");

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            int total = 0;
            while (rs.next()) {
                report.append(String.format("%-10s : %d\n", rs.getString("meal_type"), rs.getInt("count")));
                total += rs.getInt("count");
            }
            report.append("\nTotal Meals: ").append(total);

            JOptionPane.showMessageDialog(this, report.toString(), "Daily Report", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error fetching report data", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetUILabelsAndButtons() {
        studentNameLabel.setText("Name: ---");
        rollNumberLabel.setText("Roll No: ---");
        setMealButtonsEnabled(false);
    }

    private void resetSystemForNextScan() {
        resetUILabelsAndButtons();
        currentScannedBarcode = "";
        statusMessageLabel.setText("STATUS: Ready to Scan New Student");
        statusMessageLabel.setForeground(Color.DARK_GRAY);
    }

    @Override
    public void dispose() {
        if (webcam != null && webcam.isOpen()) webcam.close();
        if (captureThread != null) captureThread.interrupt();
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SmartMessUI::new);
    }
}
