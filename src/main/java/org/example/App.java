package org.example;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.dao.UserDao;
import org.example.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

// ПРАВИЛЬНІ ІМПОРТИ ВАЛІДАЦІЇ
import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Collectors;

public class App extends Application {
    private UserDao userDao;
    private final Validator validator;

    public App() {
        // Ініціалізація валідатора
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        this.validator = factory.getValidator();
    }

    @Override
    public void start(Stage stage) {
        // 1. Налаштування Spring JDBC (H2 Database)
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("org.h2.Driver");
        ds.setUrl("jdbc:h2:mem:db;DB_CLOSE_DELAY=-1");
        ds.setUsername("sa");
        ds.setPassword("");

        JdbcTemplate jdbc = new JdbcTemplate(ds);

        // Створення таблиць (4 сутності зі зв'язками для оцінки 5)
        jdbc.execute("CREATE TABLE users (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50), email VARCHAR(50))");
        jdbc.execute("CREATE TABLE categories (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50))");
        jdbc.execute("CREATE TABLE products (id INT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(50), price DOUBLE, cat_id INT, FOREIGN KEY(cat_id) REFERENCES categories(id))");
        jdbc.execute("CREATE TABLE orders (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT, status VARCHAR(20), FOREIGN KEY(user_id) REFERENCES users(id))");

        userDao = new UserDao(jdbc);

        // 2. UI Елементи
        Label label = new Label("Управління користувачами (CRUD)");
        TextField nameField = new TextField();
        nameField.setPromptText("Введіть ім'я...");

        TextField emailField = new TextField();
        emailField.setPromptText("Введіть email...");

        Button addBtn = new Button("Додати");
        Button delBtn = new Button("Видалити");
        ListView<User> listView = new ListView<>();

        // 3. Логіка кнопок
        addBtn.setOnAction(e -> {
            User user = User.builder()
                  .name(nameField.getText())
                  .email(emailField.getText())
                  .build();

            // Валідація через Hibernate Validator
            Set<ConstraintViolation<User>> violations = validator.validate(user);

            if (violations.isEmpty()) {
                userDao.save(user);
                nameField.clear();
                emailField.clear();
                refreshList(listView);
            } else {
                // Вивід помилок валідації
                String errors = violations.stream()
                      .map(ConstraintViolation::getMessage)
                      .collect(Collectors.joining("\n"));

                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Помилка валідації");
                alert.setHeaderText(null);
                alert.setContentText(errors);
                alert.showAndWait();
            }
        });

        delBtn.setOnAction(e -> {
            User selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                userDao.delete(selected.getId());
                refreshList(listView);
            }
        });

        // Компоновка вікна
        VBox root = new VBox(10, label, nameField, emailField, new HBox(10, addBtn, delBtn), listView);
        root.setPadding(new Insets(20));

        Scene scene = new Scene(root, 450, 550);
        stage.setScene(scene);
        stage.setTitle("CRUD Maven Frameworks Pro");
        stage.show();
    }

    private void refreshList(ListView<User> lv) {
        lv.getItems().setAll(userDao.findAll());
        // Налаштування відображення тексту в списку
        lv.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getId() + ". " + item.getName() + " (" + item.getEmail() + ")");
                }
            }
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}