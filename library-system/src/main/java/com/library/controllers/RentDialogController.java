package com.library.controllers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import com.library.database.DBConnection;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.stage.Stage;

public class RentDialogController {

    @FXML
    private Button btnCancel;

    @FXML
    private Button btnSave;

    @FXML
    private ComboBox<String> cmbBook;

    @FXML
    private ComboBox<String> cmbMember;

    @FXML
    private DatePicker dpDueDate;

    //Түрээсийн мэдээллийг хадгалах төлөв
    private boolean isSaved = false;
    
    @FXML
    public void initialize(){
        loadMembers();
        loadAvailableBooks();
        //Анхдагчаар 14 хоногийн хугацаа өгнө
        dpDueDate.setValue(LocalDate.now().plusDays(14));

    }

    public boolean isSaved(){
        return isSaved;
    }


    private void loadMembers() {
    String query = "SELECT member_id, name FROM member";
    try (Connection conn = DBConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(query);
         ResultSet rs = stmt.executeQuery()) {
         
        while (rs.next()) {
            // ID ба уншигчийн нэрийг холбож харуулна (Жишээ нь: "1 - Болд")
            cmbMember.getItems().add(rs.getInt("member_id") + " - " + rs.getString("name"));
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
    }

    // Үлдэгдэлтэй (quantity > 0) байгаа номуудыг ачаалах
    private void loadAvailableBooks() {
        String query = "SELECT book_id, title, available_qty FROM book WHERE available_qty > 0";
        try (Connection conn = DBConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(query);
            ResultSet rs = stmt.executeQuery()) {
         
            while (rs.next()) {
                cmbBook.getItems().add(rs.getInt("book_id") + " - " + rs.getString("title") + " /" + rs.getInt("available_qty") + "/");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void onCancelClick(ActionEvent event) {
        closeStage();
    }

    public void closeStage(){
        Stage stage = (Stage) btnCancel.getScene().getWindow();
        stage.close();
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

@FXML
void onSaveClick(ActionEvent event) {
    if (cmbMember.getValue() == null || cmbBook.getValue() == null || dpDueDate.getValue() == null) {
        showAlert("Алдаа", "Бүх талбарыг бүрэн бөглөнө үү!", Alert.AlertType.ERROR);
        return;
    }

    // ComboBox-оос ID-г салгаж авах (Жишээ нь: "1 - Болд" -> 1)
    int memberId = Integer.parseInt(cmbMember.getValue().split(" - ")[0]);
    int bookId = Integer.parseInt(cmbBook.getValue().split(" - ")[0]);
    String borrowDate = LocalDate.now().toString();
    String dueDate = dpDueDate.getValue().toString();

    Connection conn = null;
    try {
        conn = DBConnection.getConnection();
        // Түрээс бүртгэх болон үлдэгдэл хасах үйлдлийг цугт нь нэг гүйлгээ (transaction) болгох
        conn.setAutoCommit(false);

        // Түрээсийн түүхэнд нэмэх (borrow_records)
        String insertQuery = "INSERT INTO borrow_records (borrow_date, due_date, status, bookid, memberid) VALUES (?, ?, 'түрээсэлсэн', ?, ?)";
        try (PreparedStatement stmtInsert = conn.prepareStatement(insertQuery)) {
            stmtInsert.setString(1, borrowDate);
            stmtInsert.setString(2, dueDate);
            stmtInsert.setInt(3, bookId);
            stmtInsert.setInt(4, memberId);
            stmtInsert.executeUpdate();
        }

        // Номын бэлэн үлдэгдлийг (available_qty) 1-ээр хасах
        String updateQuery = "UPDATE book SET available_qty = available_qty - 1 WHERE book_id = ?";
        try (PreparedStatement stmtUpdate = conn.prepareStatement(updateQuery)) {
            stmtUpdate.setInt(1, bookId);
            stmtUpdate.executeUpdate();
        }

        conn.commit();
        isSaved = true;
        showAlert("Амжилттай", "Ном түрээсийг амжилттай бүртгэлээ.", Alert.AlertType.INFORMATION);
        closeStage();

    } catch (SQLException e) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
        }
        showAlert("Алдаа", "Хадгалахад алдаа гарлаа: " + e.getMessage(), Alert.AlertType.ERROR);
    }
}

}
