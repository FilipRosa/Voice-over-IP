package asterisk;

import asterisk.model.User;
import asterisk.repository.UserRepository;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.SQLException;

public class Controller {
    @FXML
    private TextField displayName;

    @FXML
    private CheckBox enabled;

    @FXML
    private TextField extension;

    @FXML
    private TextField firstName;

    @FXML
    private TextField lastName;

    @FXML
    private PasswordField sipPassword;

    @FXML
    private TextField username;

    @FXML
    private ListView<User> users;

    private final UserRepository userRepository = new UserRepository();
    private User selected;

    @FXML
    public void initialize() throws SQLException {
        users.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            selected = newValue;

            if (newValue != null) {
                loadUser(newValue);
            }
        });

        users.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);

                if (empty || user == null) {
                    setText(null);
                } else {
                    setText(user.getDisplayName());
                }
            }
        });

        loadUsers();
    }

    private void loadUsers() throws SQLException {
        users.getItems().setAll(userRepository.findAll());
    }

    private void loadUser(User user) {
        username.setText(user.getUsername());
        firstName.setText(user.getFirstName());
        lastName.setText(user.getLastName());
        extension.setText(user.getExtension());
        sipPassword.setText(user.getSipPassword());
        displayName.setText(user.getDisplayName());
        enabled.setSelected(user.isEnabled());
    }

    private void clearForm() {
        selected = null;

        username.clear();
        firstName.clear();
        lastName.clear();
        extension.clear();
        sipPassword.clear();
        displayName.clear();
        enabled.setSelected(true);

        users.getSelectionModel().clearSelection();
    }

    @FXML
    void deleteUser(ActionEvent event) throws SQLException {
        if (selected == null) {
            return;
        }

        userRepository.delete(selected.getId());

        clearForm();
        loadUsers();
    }

    @FXML
    void newUser(ActionEvent event) {
        clearForm();
    }

    @FXML
    void saveUser(ActionEvent event) throws SQLException {
        User user = selected;

        if (user == null) {
            user = new User();
        }

        user.setUsername(username.getText());
        user.setFirstName(firstName.getText());
        user.setLastName(lastName.getText());
        user.setExtension(extension.getText());
        user.setSipPassword(sipPassword.getText());
        user.setDisplayName(displayName.getText());
        user.setEnabled(enabled.isSelected());

        if (user.getId() == 0) {
            userRepository.insert(user);
        } else {
            userRepository.update(user);
        }

        loadUsers();
        selected = user;
    }
}
