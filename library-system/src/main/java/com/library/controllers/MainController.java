package com.library.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import java.sql.Statement;
import com.library.models.Member;
import com.library.models.Rental;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import com.library.database.DBConnection;
import com.library.models.Book;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TableColumn;
import javafx.scene.control.cell.PropertyValueFactory;

public class MainController {

    @FXML private Button btnAddBook;
    //@FXML
    //private TableView<?> tableBook;
    @FXML private TextField txtAuthor;
    @FXML private TextField txtBookName;
    @FXML private TextField txtBookSearch;
    @FXML private TextField txtIsbn;
    @FXML private TextField txtQuantity;

    //Хүснэгт болон түүний баганууд
    @FXML private TableView<Book> tableBook;
    @FXML private TableColumn<Book, Integer> colId;
    @FXML private TableColumn<Book, String> colTitle;
    @FXML private TableColumn<Book, String> colAuthor;
    @FXML private TableColumn<Book, String> colIsbn;
    @FXML private TableColumn<Book, Integer> colQuantity;
    @FXML private TableColumn<Book, Integer> colAv;

    @FXML private TextField txtOvog;
    @FXML private TextField txtNer;
    @FXML private TextField txtUtas;
    @FXML private TextField txtEmail;
    @FXML private TextField txtRegDate;

    @FXML private TextField txtHaih;

    @FXML private TableView<Member> tableMember;
    @FXML private TableColumn<Member, Integer> colMemberId;
    @FXML private TableColumn<Member, String> colSurname;
    @FXML private TableColumn<Member, String> colName;
    @FXML private TableColumn<Member, String> colPhone;
    @FXML private TableColumn<Member, String> colEmail;
    @FXML private TableColumn<Member, String> colRegDate;

    // Ном түрээс хэсгийн контроллерын элементүүд
    @FXML private Button btnRentBook;
    @FXML private Button btnReturnBook;
    @FXML private RadioButton radioAll;
    @FXML private RadioButton radioOverdue;
    @FXML private ToggleGroup filterGroup;

    @FXML private TableView<Rental> tableRental;
    @FXML private TableColumn<Rental, Integer> colRentId;          // FXML: colRentId
    @FXML private TableColumn<Rental, String> colRentMemberName;    // FXML: colRentMemberName
    @FXML private TableColumn<Rental, String> colRentBookTitle;     // FXML: colRentBookTitle
    @FXML private TableColumn<Rental, String> colRentDate;          // FXML: colRentDate
    @FXML private TableColumn<Rental, String> colReturnDate;        // FXML: colReturnDate (Буцааж өгөх ёстой өдөр)
    @FXML private TableColumn<Rental, String> colRentStatus;        // FXML: colRentStatus

    private ObservableList<Rental> rentalList = FXCollections.observableArrayList();
    private FilteredList<Rental> filteredRentals; // Жагсаалтыг хадгалах тусгай лист
    private ObservableList<Book> bookList = FXCollections.observableArrayList();
    private ObservableList<Member> memberList = FXCollections.observableArrayList();

    @FXML
    public void initialize(){
        // 1. Хүснэгтийн багануудыг Book классын Property-нуудтай холбох
        // АНХААРАХ: Энд бичсэн нэрс Book.java доторх хувьсагчийн нэртэй яг таг таарах ёстой
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colAuthor.setCellValueFactory(new PropertyValueFactory<>("author"));
        colIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colQuantity.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colAv.setCellValueFactory(new PropertyValueFactory<>("availableQty"));

        // 2. Өгөгдлийн сангаас номуудаа уншиж хүснэгтэд хийх
        loadBooksFromDatabase();

        colMemberId.setCellValueFactory(new PropertyValueFactory<>("memberId"));
        colSurname.setCellValueFactory(new PropertyValueFactory<>("surname"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colRegDate.setCellValueFactory(new PropertyValueFactory<>("regDate"));
        
        loadMembersFromDatabase();


        // Уншигчийн хүснэгтээс мөр сонгох үед Текст талбаруудыг дүүргэх
        tableMember.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                txtOvog.setText(newValue.getSurname() != null ? newValue.getSurname() : "");
                txtNer.setText(newValue.getName() != null ? newValue.getName() : "");
                txtUtas.setText(newValue.getPhone() != null ? newValue.getPhone() : "");
                txtEmail.setText(newValue.getEmail() != null ? newValue.getEmail() : "");
                if(txtRegDate != null) {
                    txtRegDate.setText(newValue.getRegDate() != null ? newValue.getRegDate() : "");
                }
            }
        });

        tableBook.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, book) -> {
            if (book != null) {
                txtBookName.setText(book.getTitle());
                txtAuthor.setText(book.getAuthor());
                txtIsbn.setText(book.getIsbn());
                txtQuantity.setText(String.valueOf(book.getQuantity()));
            }
        });

        // --- Түрээсийн хүснэгтийн багануудыг холбох ---
        colRentId.setCellValueFactory(new PropertyValueFactory<>("recordId"));
        colRentMemberName.setCellValueFactory(new PropertyValueFactory<>("memberName"));
        colRentBookTitle.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colRentDate.setCellValueFactory(new PropertyValueFactory<>("borrowDate"));
        colReturnDate.setCellValueFactory(new PropertyValueFactory<>("dueDate"));
        colRentStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // --- Түрээсийн Радио товчны шүүлтүүр ---
        // 3. Дүүрсэн rentalList дээр суурилж шүүлтүүрийн листийг үүсгэх
        filteredRentals = new FilteredList<>(rentalList, r -> true);

        // 4. ХҮСНЭГТЭД БУРУУ ЛИСТИЙГ БИШ, ШҮҮЛТҮҮРТЭЙ ЛИСТИЙГ ОНООХ
        tableRental.setItems(filteredRentals);

        // 5. Радио товчлуурын шүүлтүүрийг ажиллагаанд оруулах
        if (filterGroup != null) {
            filterGroup.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
                if (newToggle == radioOverdue) {
                    // Зөвхөн "хэтэрсэн" төлөвтэйг шүүж харуулна
                    filteredRentals.setPredicate(rental -> rental.getStatus() != null && rental.getStatus().equalsIgnoreCase("хэтэрсэн"));
                } else {
                    // "Бүгд" сонгогдсон үед бүгдийг харуулна
                    filteredRentals.setPredicate(rental -> true);
                }
            });
        }

        loadRentalsFromDatabase();

        //booklist дээр суурилсан шүүлтүүртэй жагсаалт үүсгэх
        FilteredList<Book> filteredData = new FilteredList<>(bookList, b -> true);

        // Хайлтын текст талбарт өөрчлөлт орох бүрийг ажиглах (Listener)
        txtBookSearch.textProperty().addListener((observable1, oldValue, newValue) -> {
            filteredData.setPredicate(book -> {
                // Хэрэв хайлтын талбар хоосон байвал бүх номыг харуулна
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                // Жижиг, том үсгийн зөрүүг арилгахын тулд хайлтын текстийг жижиг үсэг рүү хөрвүүлнэ
                String lowerCaseFilter = newValue.toLowerCase();

                // Номын нэрээр хайх
                if (book.getTitle().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                // Зохиогчийн нэрээр хайх
                else if (book.getAuthor().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                // ISBN кодоор хайх
                else if (book.getIsbn().contains(lowerCaseFilter)) {
                    return true;
                }
                return false; // Дээрх нөхцөлүүд таарахгүй бол хүснэгтэд харуулахгүй
            });
        });

        // Хэрэв хүснэгт эрэмбэлэгдсэн (Sorted) байвал түүнийг алдагдуулахгүй хадгалах холболт
        SortedList<Book> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(tableBook.comparatorProperty());

        // Эцсийн шүүгдсэн, эрэмбэлэгдсэн датагаа хүснэгтэд оноох
        tableBook.setItems(sortedData);


        // memberList дээр суурилсан шүүлтүүртэй жагсаалт үүсгэх
        FilteredList<Member> filteredMembers = new FilteredList<>(memberList, m -> true);

        // Хайлтын текст талбарт (txtHaih) өөрчлөлт орох бүрийг ажиглах (Listener)
        txtHaih.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredMembers.setPredicate(member -> {
                // Хэрэв хайлтын талбар хоосон байвал бүх уншигчийг харуулна
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                // Жижиг, том үсгийн зөрүүг арилгах
                String lowerCaseFilter = newValue.toLowerCase().trim();

                // 1. Овгоор хайх
                if (member.getSurname() != null && member.getSurname().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                // 2. Нэрээр хайх
                else if (member.getName() != null && member.getName().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                // 3. Утасны дугаараар хайх
                else if (member.getPhone() != null && member.getPhone().contains(lowerCaseFilter)) {
                    return true;
                }
                // 4. Имейл хаягаар хайх
                else if (member.getEmail() != null && member.getEmail().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                
                return false; // Дээрх нөхцөлүүд таарахгүй бол хүснэгтэд харуулахгүй
            });
        });

        // Хэрэв хүснэгт эрэмбэлэгдсэн (Sorted) байвал түүнийг алдагдуулахгүй хадгалах холболт
        SortedList<Member> sortedMembers = new SortedList<>(filteredMembers);
        sortedMembers.comparatorProperty().bind(tableMember.comparatorProperty());

        // Эцсийн шүүгдсэн, эрэмбэлэгдсэн датагаа уншигчийн хүснэгтэд оноох
        tableMember.setItems(sortedMembers);
    }

    @FXML
    void onAddBookClick(ActionEvent event) {
        String title = txtBookName.getText();
        String author = txtAuthor.getText();
        String isbn = txtIsbn.getText();
        String qtyStr = txtQuantity.getText();

        if (title.isEmpty() || author.isEmpty() || isbn.isEmpty() || qtyStr.isEmpty()) {
            showAlert("Алдаа", "Бүх талбарыг бөглөнө үү!", Alert.AlertType.ERROR);
            return;
        }

        String insertQuery = "INSERT INTO book (title, author, isbn, quantity, available_qty) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection(); 
             PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
            
            pstmt.setString(1, title);
            pstmt.setString(2, author);
            pstmt.setString(3, isbn);
            pstmt.setInt(4, Integer.parseInt(qtyStr));
            pstmt.setInt(5, Integer.parseInt(qtyStr)); // availableQty-г quantity-тай тэнцүү болгох
            
            pstmt.executeUpdate();
            
            txtBookName.clear();
            txtAuthor.clear();
            txtIsbn.clear();
            txtQuantity.clear();
            
            loadBooksFromDatabase(); // Хүснэгтийг шинэчлэх
            showAlert("Амжилттай", "Шинэ ном амжилттай бүртгэгдлээ.", Alert.AlertType.INFORMATION);
            
        } catch (NumberFormatException e) {
            showAlert("Алдаа", "Тоо ширхэг талбарт заавал тоо оруулна уу!", Alert.AlertType.ERROR);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Алдаа", "Өгөгдлийн санд хадгалахад алдаа гарлаа.", Alert.AlertType.ERROR);
        }
    }

    // MySQL-ээс өгөгдөл унших функц
    private void loadBooksFromDatabase() {
        bookList.clear(); // Хуучин жагсаалтыг цэвэрлэх
        String query = "SELECT * FROM book"; // Өгөгдлийн сангийн хүснэгтийн нэртэй таарах ёстой!
        
        try (Connection conn = DBConnection.getConnection(); 
             Statement stmt = conn.createStatement(); 
             ResultSet rs = stmt.executeQuery(query)) {
            
            // Alert alert = new Alert(AlertType.INFORMATION, "Holbogdson baina XD");
            // alert.showAndWait();
            // Alert alert1 = new Alert(AlertType.INFORMATION, "HAHAs" + rs.getMetaData().getColumnCount());
            // alert1.showAndWait();
            
            while (rs.next()) {
                // Өгөгдлийн сангаас уншсан өгөгдлөөр шинэ Book объект үүсгэж жагсаалтад нэмэх
                // Өгөгдлийн сангийн library_db-д байгаа book хүснэгтийн багануудын нэртэй таарах ёстой!
                bookList.add(new Book(
                    rs.getInt("book_id"),
                    rs.getString("title"),
                    rs.getString("author"),
                    rs.getString("isbn"),
                    rs.getInt("quantity"),
                    rs.getInt("available_qty")
                ));
            }
            
            // Alert alert2 = new Alert(AlertType.INFORMATION, "HAHAs" + bookList.size());
            // alert2.showAndWait();
            
            // Хүснэгтэд листийг оноох
            if (tableBook != null) {
                tableBook.setItems(bookList);
                System.out.println("TableView-d amjilttai holboloo. Nomiin too: " + bookList.size());
            } else {
                System.err.println("Aldaa 'tableBook' java codetoi holbogdohgui bn. (null)!");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadMembersFromDatabase() {
        memberList.clear();
        String query = "SELECT * FROM member";
        
        try (Connection conn = DBConnection.getConnection(); 
             Statement stmt = conn.createStatement(); 
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                memberList.add(new Member(
                    rs.getInt("member_id"),
                    rs.getString("surname"),
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("email"),
                    rs.getTimestamp("reg_date") == null ? "" : rs.getTimestamp("reg_date").toString()
                ));
            }
            tableMember.setItems(memberList);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void onUnshigchNemeh(ActionEvent event) {
        String surname = txtOvog.getText();
        String name = txtNer.getText();
        String phone = txtUtas.getText();
        String email = txtEmail.getText();
        
        if (surname == null || surname.trim().isEmpty() || 
            name == null || name.trim().isEmpty() || 
            phone == null || phone.trim().isEmpty() || 
            email == null || email.trim().isEmpty()) {
            showAlert("Алдаа", "Бүх талбарыг бөглөнө үү!", Alert.AlertType.ERROR);
            return;
        }

        String sql = "INSERT INTO member(surname, name, phone, email, reg_date) VALUES (?, ?, ?, ?, NOW())";
        
        try (Connection conn = DBConnection.getConnection(); 
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, surname.trim());
            ps.setString(2, name.trim());
            ps.setString(3, phone.trim());
            ps.setString(4, email.trim());
            ps.executeUpdate();
            
            loadMembersFromDatabase(); 
            
            txtOvog.clear(); txtNer.clear(); txtUtas.clear(); txtEmail.clear();
            if(txtRegDate != null) txtRegDate.clear();

            showAlert("Амжилттай", "Шинэ уншигч амжилттай бүртгэгдлээ.", Alert.AlertType.INFORMATION);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Алдаа", "Өгөгдлийн санд хадгалахад алдаа гарлаа: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    @FXML
    void onUnshigchZasah(ActionEvent event) {
        Member selectedMember = tableMember.getSelectionModel().getSelectedItem();
        if (selectedMember == null) {
            showAlert("Алдаа", "Засах уншигчаа хүснэгтээс сонгоно уу!", Alert.AlertType.ERROR);
            return;
        }

        String surname = txtOvog.getText();
        String name = txtNer.getText();
        String phone = txtUtas.getText();
        String email = txtEmail.getText();

        if (surname == null || surname.isEmpty() || name == null || name.isEmpty() || phone == null || phone.isEmpty() || email == null || email.isEmpty()) {
            showAlert("Алдаа", "Талбаруудыг хоосон орхиж болохгүй!", Alert.AlertType.ERROR);
            return;
        }

        String sql = "UPDATE member SET surname=?, name=?, phone=?, email=? WHERE member_id=?";
        
        try (Connection conn = DBConnection.getConnection(); 
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, surname.trim());
            ps.setString(2, name.trim());
            ps.setString(3, phone.trim());
            ps.setString(4, email.trim());
            ps.setInt(5, selectedMember.getMemberId());
            
            ps.executeUpdate();
            loadMembersFromDatabase(); 
            
            txtOvog.clear(); txtNer.clear(); txtUtas.clear(); txtEmail.clear();
            if(txtRegDate != null) txtRegDate.clear();

            showAlert("Амжилттай", "Уншигчийн мэдээлэл шинэчлэгдлээ!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Алдаа", "Баазыг шинэчлэхэд алдаа гарлаа!", Alert.AlertType.ERROR);
        }
    }

    @FXML
    void onUnshigchUstgah(ActionEvent event) {
    Member selectedMember = tableMember.getSelectionModel().getSelectedItem();
    if (selectedMember == null) {
        showAlert("Алдаа", "Устгах уншигчаа хүснэгтээс сонгоно уу!", Alert.AlertType.ERROR);
        return;
    }

    // Түрээсийн түүхтэй холбоотой алдааг шийдэх: Эхлээд түүний түрээсийн бичлэгүүдийг устгана
    String deleteRentalsSql = "DELETE FROM borrow_records WHERE memberid = ?";
    String deleteMemberSql = "DELETE FROM member WHERE member_id = ?";
    
    try (Connection conn = DBConnection.getConnection()) {
        // Хоёр үйлдлийг цугт нь найдвартай хийх үүднээс:
        conn.setAutoCommit(false); 
        
        // 1. Түрээсийн бичлэгийг устгах
        try (PreparedStatement ps1 = conn.prepareStatement(deleteRentalsSql)) {
            ps1.setInt(1, selectedMember.getMemberId());
            ps1.executeUpdate();
        }
        
        // 2. Уншигчийг устгах
        try (PreparedStatement ps2 = conn.prepareStatement(deleteMemberSql)) {
            ps2.setInt(1, selectedMember.getMemberId());
            ps2.executeUpdate();
        }
        
        conn.commit(); // Баазад хадгалах
        loadMembersFromDatabase(); // Хүснэгт шинэчлэх
        
        // ШИНЭЧЛЭГДСЭН ТАЛБАРУУДЫГ ЦЭВЭРЛЭХ ХЭСЭг
        txtOvog.clear(); 
        txtNer.clear(); 
        txtUtas.clear(); 
        txtEmail.clear();
        if (txtRegDate != null) txtRegDate.clear();
        
        showAlert("Амжилттай", "Уншигч болон түүний түрээсийн түүх устлаа.", Alert.AlertType.INFORMATION);
    } catch (SQLException e) {
        e.printStackTrace();
        showAlert("Алдаа", "Устгах явцад алдаа гарлаа!", Alert.AlertType.ERROR);
    }
}

    @FXML
    void onClickNomZasah(ActionEvent event) {
        Book selectedBook = tableBook.getSelectionModel().getSelectedItem();
        if (selectedBook == null) {
            showAlert("Алдаа", "Ном сонгоно уу!", Alert.AlertType.ERROR);
            return;
        }

        String title = txtBookName.getText();
        String author = txtAuthor.getText();
        String isbn = txtIsbn.getText();
        int qty;
        
        try {
            qty = Integer.parseInt(txtQuantity.getText());
        } catch (NumberFormatException e) {
            showAlert("Алдаа", "Тоо ширхэг зөв оруулна уу!", Alert.AlertType.ERROR);
            return;
        }

        String sql = "UPDATE book SET title=?, author=?, isbn=?, quantity=?, available_qty=? WHERE book_id=?";
        
        try (Connection conn = DBConnection.getConnection(); 
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, isbn);
            ps.setInt(4, qty);
            ps.setInt(5, qty);
            ps.setInt(6, selectedBook.getId());
            
            ps.executeUpdate();
            loadBooksFromDatabase();
            
            txtBookName.clear();
            txtAuthor.clear();
            txtIsbn.clear();
            txtQuantity.clear();
            
            showAlert("Амжилттай", "Ном шинэчлэгдлээ!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Алдаа", "DB update алдаа!", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void loadRentalsFromDatabase() {
        System.out.println("👉 loadRentalsFromDatabase STARTED"); 
        rentalList.clear();
        
        // Өгөгдлийн сангийн borrow_records хүснэгтийн баганаар JOIN хийж унших
        String query = "SELECT br.record_id, m.name AS member_name, b.title AS book_title, " +
                       "br.borrow_date, br.due_date, br.return_date, br.status " +
                       "FROM borrow_records br " +
                       "INNER JOIN book b ON br.bookid = b.book_id " +
                       "INNER JOIN member m ON br.memberid = m.member_id";
                       
        try (Connection conn = DBConnection.getConnection(); 
             Statement stmt = conn.createStatement(); 
             ResultSet rs = stmt.executeQuery(query)) {
            
            // showAlert("Түрээс", "Холбогдсон", Alert.AlertType.INFORMATION);
            while (rs.next()) {
                String actualReturn = rs.getString("return_date");
                if (actualReturn == null || actualReturn.isEmpty()) {
                    actualReturn = "-"; // Буцаагаагүй бол зураасаар орлуулах
                }
                
                rentalList.add(new Rental(
                    rs.getInt("record_id"),
                    rs.getString("member_name"),
                    rs.getString("book_title"),
                    rs.getString("borrow_date"),
                    rs.getString("due_date"),
                    actualReturn,
                    rs.getString("status")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Turees aldaa! " + e.getMessage());
        }
        System.out.println("Rentals loaded: " + rentalList.size());
    }

    @FXML
    void onRentBookClick(ActionEvent event) {
        try {
        // rent_dialog.fxml файлыг унших
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/com/library/rent_dialog.fxml"));
        javafx.scene.Parent root = loader.load();

        RentDialogController dialogController = loader.getController();

        // Шинэ Stage (Цонх) үүсгэх
        javafx.stage.Stage stage = new javafx.stage.Stage();
        stage.setTitle("Номын шинэ түрээс бүртгэх");
        stage.initModality(javafx.stage.Modality.APPLICATION_MODAL); // Үндсэн цонхыг түгжих
        stage.setScene(new javafx.scene.Scene(root));
        stage.showAndWait(); // Цонхыг хаагдтал хүлээх

        // Хэрэв амжилттай хадгалагдсан бол хүснэгтүүдийг дахин ачаалж шинэчилнэ
        if (dialogController.isSaved()) {
            loadRentalsFromDatabase(); // Түрээсийн хүснэгт шинэчлэх
            loadBooksFromDatabase();    // Номын үлдэгдэл тоо ширхэг шинэчлэх
        }
    } 
    catch (java.io.IOException e) {
        System.err.println("Tureesiin tsohn neehed aldaa garlaa." + e.getMessage());
        e.printStackTrace();
    }
    }

    @FXML
    void onReturnBookClick(ActionEvent event) {
        // 1. Түрээсийн хүснэгтээс сонгогдсон мөрийг авна
        Rental selectedRental = tableRental.getSelectionModel().getSelectedItem();
        
        if (selectedRental == null) {
            showAlert("Алдаа", "Буцаах түрээсийн бичлэгийг хүснэгтээс сонгоно уу!", Alert.AlertType.ERROR);
            return;
        }

        // Хэрэв аль хэдийн буцаачихсан ном бол дахин буцаах шаардлагагүй
        if ("буцаасан".equalsIgnoreCase(selectedRental.getStatus())) {
            showAlert("Анхааруулга", "Энэ ном аль хэдийн буцаагдсан байна!", Alert.AlertType.WARNING);
            return;
        }

        // Өнөөдрийн огноог авах (java.time.LocalDate)
        String todayDate = java.time.LocalDate.now().toString();

        // 2. SQL тушаалуудыг бэлдэх
        // - Түрээсийн төлөв шинэчлэх SQL (Түрээсийн ID-аар)
        String updateRentalSql = "UPDATE borrow_records SET status = 'буцаасан', return_date = ? WHERE record_id = ?";
        // - Номын бэлэн үлдэгдлийг 1-ээр нэмэх SQL (Номын нэрээр хайж ID-г нь олох эсвэл шууд нэрээр нь UPDATE хийх)
        String updateBookSql = "UPDATE book SET available_qty = available_qty + 1 WHERE title = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Гүйлгээг (Transaction) эхлүүлэх

            // Түрээсийн хүснэгтийг шинэчлэх
            try (PreparedStatement psRental = conn.prepareStatement(updateRentalSql)) {
                psRental.setString(1, todayDate);
                psRental.setInt(2, selectedRental.getRecordId());
                psRental.executeUpdate();
            }

            // Номын үлдэгдлийг нэмэх
            try (PreparedStatement psBook = conn.prepareStatement(updateBookSql)) {
                psBook.setString(1, selectedRental.getBookTitle());
                psBook.executeUpdate();
            }

            conn.commit(); // Алдаагүй бол баазад бүрэн хадгалах
            
            // 3. Хүснэгтүүдийг дахин ачаалж датаг шинэчлэх
            loadRentalsFromDatabase();
            loadBooksFromDatabase();

            showAlert("Амжилттай", "Ном амжилттай буцаагдлаа.", Alert.AlertType.INFORMATION);

        } catch (SQLException e) {
            // Алдаа гарвал хийсэн өөрчлөлтүүдийг цуцлах (Rollback)
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            e.printStackTrace();
            showAlert("Алдаа", "Ном буцаахад алдаа гарлаа: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
}

