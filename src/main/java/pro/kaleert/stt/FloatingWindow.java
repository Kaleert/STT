package pro.kaleert.stt;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.awt.KeyboardFocusManager;
import java.awt.KeyEventDispatcher;
import java.awt.Point;
import java.awt.event.KeyEvent;

public final class FloatingWindow {
    private final JFrame frame = new JFrame("STT Input");
    private final JLabel titleLabel = new JLabel("STT input", SwingConstants.LEFT);
    private final JLabel statusLabel = new JLabel("Нажмите хоткей, чтобы начать запись", SwingConstants.LEFT);
    private final JLabel detailLabel = new JLabel("Язык определяется по текущей раскладке", SwingConstants.LEFT);
    private final JProgressBar progressBar = new JProgressBar();
    private final JButton actionButton = new JButton("Стоп");
    private final JButton cancelButton = new JButton("Отмена");
    private final JButton hideButton = new JButton("Скрыть");
    private final BiConsumer<Integer, Integer> positionListener;
    private JPanel rootPanel;
    private Point dragOffset = new Point();
    private KeyEventDispatcher keyDispatcher;
    private Runnable shortcutHandler = null;
    private Runnable actionHandler = () -> {
    };
    private Runnable cancelHandler = () -> {
    };
    private Runnable hideHandler = () -> {
    };

    public FloatingWindow(BiConsumer<Integer, Integer> positionListener) {
        this.positionListener = Objects.requireNonNull(positionListener);
        buildUi();
        // use normal titlebar dragging; remove custom body-drag listeners
        // (no extra listeners here)
    }

    public void setShortcutHandler(Runnable handler) {
        this.shortcutHandler = handler;
    }

    public void showIdle(int x, int y, String activeLanguage) {
        SwingUtilities.invokeLater(() -> {
            titleLabel.setText("STT input");
            statusLabel.setText("Нажмите хоткей, чтобы начать запись");
            detailLabel.setText("Текущий язык: " + activeLanguage);
            progressBar.setIndeterminate(false);
            actionButton.setVisible(false);
            cancelButton.setVisible(false);
            hideButton.setVisible(true);
            frame.setLocation(x, y);
            frame.setVisible(true);
        });
    }

    public void showRecording(int x, int y, String activeLanguage, Runnable stopAction, Runnable cancelAction) {
        SwingUtilities.invokeLater(() -> {
            titleLabel.setText("Идёт запись");
            statusLabel.setText("Enter завершает, Esc отменяет");
            detailLabel.setText("Распознавание будет отправлено как язык: " + activeLanguage);
            progressBar.setIndeterminate(true);
            actionButton.setText("Завершить");
            actionHandler = stopAction;
            cancelHandler = cancelAction;
            actionButton.setVisible(true);
            cancelButton.setVisible(true);
            hideButton.setVisible(false);
            setActiveWindowMode(true);
            frame.setLocation(x, y);
            frame.setVisible(true);
        });
    }

    public void showWorking(int x, int y, String activeLanguage) {
        SwingUtilities.invokeLater(() -> {
            titleLabel.setText("Распознавание");
            statusLabel.setText("Cloudflare Workers AI обрабатывает аудио");
            detailLabel.setText("Язык: " + activeLanguage);
            progressBar.setIndeterminate(true);
            actionButton.setVisible(false);
            cancelButton.setVisible(true);
            hideButton.setVisible(false);
            setActiveWindowMode(false);
            frame.setLocation(x, y);
            frame.setVisible(true);
        });
    }

    public void showResult(int x, int y, String text) {
        SwingUtilities.invokeLater(() -> {
            titleLabel.setText("Готово");
            statusLabel.setText(shorten(text, 72));
            detailLabel.setText("Текст вставлен в активное поле");
            progressBar.setIndeterminate(false);
            actionButton.setVisible(false);
            cancelButton.setVisible(false);
            hideButton.setVisible(true);
            setActiveWindowMode(false);
            frame.setLocation(x, y);
            frame.setVisible(true);
        });
    }

    public void showCancelled(int x, int y) {
        SwingUtilities.invokeLater(() -> {
            titleLabel.setText("Отменено");
            statusLabel.setText("Ввод отменён");
            detailLabel.setText("Ничего не было отправлено и вставлено");
            progressBar.setIndeterminate(false);
            actionButton.setVisible(false);
            cancelButton.setVisible(false);
            hideButton.setVisible(true);
            setActiveWindowMode(false);
            frame.setLocation(x, y);
            frame.setVisible(true);
        });
    }

    public void showError(int x, int y, String message) {
        SwingUtilities.invokeLater(() -> {
            titleLabel.setText("Ошибка");
            statusLabel.setText(shorten(message, 72));
            detailLabel.setText("Проверьте API, микрофон и раскладку");
            progressBar.setIndeterminate(false);
            actionButton.setVisible(false);
            cancelButton.setVisible(false);
            hideButton.setVisible(true);
            setActiveWindowMode(false);
            frame.setLocation(x, y);
            frame.setVisible(true);
        });
    }

    public void hide() {
        SwingUtilities.invokeLater(() -> frame.setVisible(false));
    }

    public boolean isVisible() {
        return frame.isVisible();
    }

    public void setHideAction(Runnable hideAction) {
        hideHandler = hideAction;
    }

    private void buildUi() {
        FlatLightLaf.setup();
        UIManager.put("TitlePane.unifiedBackground", true);
            // decorated window with KDE system buttons
            frame.setUndecorated(false);
            frame.setType(Window.Type.NORMAL);
        frame.setAlwaysOnTop(true);
        frame.setAutoRequestFocus(false);
        frame.setFocusableWindowState(false);
        frame.setResizable(false);
        frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        frame.setSize(new Dimension(420, 140));

        rootPanel = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
            }
        };
        rootPanel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        rootPanel.setBackground(new Color(28, 30, 34));

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 18f));
        titleLabel.setForeground(Color.WHITE);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 13f));
        statusLabel.setForeground(new Color(200, 200, 200));
        detailLabel.setForeground(new Color(150, 150, 150));

        JPanel textPanel = new JPanel(new BorderLayout(0, 6));
        textPanel.setOpaque(false);
        textPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel labels = new JPanel(new BorderLayout(0, 4));
        labels.setOpaque(false);
        labels.add(statusLabel, BorderLayout.NORTH);
        labels.add(detailLabel, BorderLayout.CENTER);
        textPanel.add(labels, BorderLayout.CENTER);

        progressBar.setIndeterminate(false);
        progressBar.setStringPainted(false);
        progressBar.setBackground(new Color(60, 63, 65));
        progressBar.setForeground(new Color(60, 200, 120));

        JPanel footer = new JPanel(new BorderLayout(0, 10));
        footer.setOpaque(false);
        footer.add(progressBar, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        actionButton.addActionListener(event -> actionHandler.run());
        cancelButton.addActionListener(event -> cancelHandler.run());
        hideButton.addActionListener(event -> hideHandler.run());
        // style buttons
        actionButton.setBackground(new Color(60, 200, 120));
        actionButton.setForeground(Color.BLACK);
        cancelButton.setBackground(new Color(220, 70, 70));
        cancelButton.setForeground(Color.WHITE);
        hideButton.setBackground(new Color(60, 63, 65));
        hideButton.setForeground(Color.WHITE);
        buttons.add(cancelButton);
        buttons.add(actionButton);
        buttons.add(hideButton);
        footer.add(buttons, BorderLayout.SOUTH);

        rootPanel.add(textPanel, BorderLayout.CENTER);
        rootPanel.add(footer, BorderLayout.SOUTH);
        frame.setContentPane(rootPanel);
        frame.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent event) {
                if (frame.isShowing()) {
                    positionListener.accept(frame.getX(), frame.getY());
                }
            }
        });
    }

    private void setActiveWindowMode(boolean active) {
        if (active) {
            frame.setAutoRequestFocus(true);
            frame.setFocusableWindowState(true);
            frame.toFront();
            frame.requestFocus();
            rootPanel.setBackground(new Color(45, 47, 51));
            titleLabel.setForeground(new Color(255, 200, 200));
            progressBar.setIndeterminate(true);
            // show a prominent recording indicator
            statusLabel.setText("Recording — press Enter to finish, Esc to cancel");
            installKeyDispatcher();
        } else {
            frame.setAutoRequestFocus(false);
            frame.setFocusableWindowState(false);
            titleLabel.setForeground(Color.WHITE);
            rootPanel.setBackground(new Color(28, 30, 34));
            progressBar.setIndeterminate(false);
            uninstallKeyDispatcher();
        }
    }

    private void installKeyDispatcher() {
        if (keyDispatcher != null) return;
        keyDispatcher = e -> {
            if (e.getID() != KeyEvent.KEY_PRESSED) return false;
            if (!frame.isActive() && !frame.isFocused()) return false;
            int code = e.getKeyCode();
            int mods = e.getModifiersEx();
            boolean ctrl = (mods & KeyEvent.CTRL_DOWN_MASK) != 0;
            boolean shift = (mods & KeyEvent.SHIFT_DOWN_MASK) != 0;
            boolean alt = (mods & KeyEvent.ALT_DOWN_MASK) != 0;
            if (ctrl && code == KeyEvent.VK_H) {
                if (shortcutHandler != null) {
                    SwingUtilities.invokeLater(shortcutHandler);
                }
                return true;
            }
            if (ctrl && shift && code == KeyEvent.VK_H) {
                if (shortcutHandler != null) {
                    SwingUtilities.invokeLater(shortcutHandler);
                }
                return true;
            }
            if (ctrl && alt && code == KeyEvent.VK_H) {
                if (shortcutHandler != null) {
                    SwingUtilities.invokeLater(shortcutHandler);
                }
                return true;
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyDispatcher);
    }

    private void uninstallKeyDispatcher() {
        if (keyDispatcher == null) return;
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyDispatcher);
        keyDispatcher = null;
    }

    private String shorten(String text, int maxLength) {
        String trimmed = text.replace('\n', ' ').trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, maxLength - 3) + "...";
    }
}
