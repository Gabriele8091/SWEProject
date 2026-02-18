import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

final class InputHandler implements KeyListener {
    private static final int KEY_ARRAY_SIZE = 256;

    private final boolean[] keys = new boolean[KEY_ARRAY_SIZE];
    private boolean up, down, left, right, run;

    // Attacco: continuo (si può tenere premuto, gestito con cooldown in Entity)
    private boolean attack;

    // Azioni one-shot (si attivano solo una volta per pressione)
    private boolean swapPressed, interactPressed, usePressed;
    private boolean swapConsumed, interactConsumed, useConsumed;

    private JFrame gameFrame;
    private boolean isFullscreen = true;

    public void setGameFrame(final JFrame frame) {
        this.gameFrame = frame;
    }

    public void update() {
        up = keys[KeyEvent.VK_W];
        down = keys[KeyEvent.VK_S];
        left = keys[KeyEvent.VK_A];
        right = keys[KeyEvent.VK_D];
        run = keys[KeyEvent.VK_SHIFT];

        // Attacco: continuo (il cooldown è gestito in Entity.canAttack())
        attack = keys[KeyEvent.VK_X];

        // Azioni one-shot: si attivano solo se il tasto è premuto E non è già stato consumato
        swapPressed = keys[KeyEvent.VK_RIGHT] && !swapConsumed;
        interactPressed = keys[KeyEvent.VK_E] && !interactConsumed;
        usePressed = keys[KeyEvent.VK_F] && !useConsumed;

        // Segna come consumato se il tasto è premuto
        if (keys[KeyEvent.VK_RIGHT]) swapConsumed = true;
        if (keys[KeyEvent.VK_E]) interactConsumed = true;
        if (keys[KeyEvent.VK_F]) useConsumed = true;

        // Reset consumato quando il tasto viene rilasciato
        if (!keys[KeyEvent.VK_RIGHT]) swapConsumed = false;
        if (!keys[KeyEvent.VK_E]) interactConsumed = false;
        if (!keys[KeyEvent.VK_F]) useConsumed = false;
    }

    // Getters per permettere al GameCharacter di leggere lo stato degli input
    public boolean isUp() {
        return up;
    }

    public boolean isDown() {
        return down;
    }

    public boolean isLeft() {
        return left;
    }

    public boolean isRight() {
        return right;
    }

    public boolean isAttack() {
        return attack;
    }

    public boolean isSwap() {
        return swapPressed;
    }

    public boolean isInteract() {
        return interactPressed;
    }

    public boolean isUse() {
        return usePressed;
    }

    public boolean isRun() {
        return run;
    }

    private void toggleFullscreen() {
        if (gameFrame == null) return;

        if (isFullscreen) {
            // Passa a finestra
            gameFrame.dispose();
            gameFrame.setUndecorated(false);
            gameFrame.setExtendedState(JFrame.NORMAL);
            gameFrame.setSize(800, 600);
            gameFrame.setLocationRelativeTo(null);
            gameFrame.setVisible(true);
            isFullscreen = false;
        } else {
            // Passa a schermo intero
            gameFrame.dispose();
            gameFrame.setUndecorated(true);
            gameFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            gameFrame.setVisible(true);
            isFullscreen = true;
        }

        // Richiedi focus al GamePanel dopo che la finestra è visibile
        SwingUtilities.invokeLater(() -> {
            if (gameFrame.getContentPane().getComponentCount() > 0) {
                gameFrame.getContentPane().getComponent(0).requestFocusInWindow();
            }
        });
    }

    @Override
    public void keyTyped(final KeyEvent e) {
        // Not used
    }

    @Override
    public void keyPressed(final KeyEvent e) {
        // ESC per uscire dal gioco
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
            System.exit(0);
        }

        // F11 per toggle fullscreen
        if (e.getKeyCode() == KeyEvent.VK_F11) {
            toggleFullscreen();
            return;
        }

        if (e.getKeyCode() < keys.length) {
            keys[e.getKeyCode()] = true;
        }
    }

    @Override
    public void keyReleased(final KeyEvent e) {
        if (e.getKeyCode() < keys.length) {
            keys[e.getKeyCode()] = false;
        }

    }
}
