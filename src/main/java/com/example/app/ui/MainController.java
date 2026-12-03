package com.example.app.ui;

import com.example.app.AppMetadata;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

/**
 * Shell controller: owns the sidebar navigation and swaps the content area.
 */
public class MainController {

    private static final Logger logger = LoggerFactory.getLogger(MainController.class);

    @FXML
    private StackPane contentArea;

    @FXML
    private Label brandLabel;

    @FXML
    private Label versionLabel;

    @FXML
    private ToggleButton homeButton;

    @FXML
    private ToggleButton settingsButton;

    @FXML
    private ToggleGroup navGroup;

    private final Views views;

    public MainController(Views views) {
        this.views = views;
    }

    @FXML
    private void initialize() {
        brandLabel.setText(AppMetadata.name());
        versionLabel.setText("v" + AppMetadata.version());
        // A ToggleGroup allows deselecting the active button; keep one selected.
        navGroup.selectedToggleProperty().addListener((obs, old, current) -> {
            if (current == null && old != null) {
                old.setSelected(true);
            }
        });
        showHome();
    }

    @FXML
    private void showHome() {
        homeButton.setSelected(true);
        setContent("home-view.fxml");
    }

    @FXML
    private void showSettings() {
        settingsButton.setSelected(true);
        setContent("settings-view.fxml");
    }

    private void setContent(String fxmlName) {
        logger.info("Navigation requested: view={}", fxmlName);
        contentArea.getChildren().setAll(views.load(fxmlName));
        logger.debug("Navigation completed: view={}", fxmlName);
    }
}
