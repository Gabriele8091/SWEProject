import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

final class InputHandler implements KeyListener {
    private final boolean[] keys = new boolean[256];
    private boolean up, down, left, right, run;
    private boolean mouseAttack, attack;
    private boolean swapPressed, interactPressed, usePressed;
    private boolean swapConsumed, interactConsumed, useConsumed;
    private boolean infoConsumed;
    private JFrame gameFrame;
    private GamePanel gamePanel;
    private boolean isFullscreen = true;

    public void setGameFrame(JFrame frame) { gameFrame = frame; }
    public void setGamePanel(GamePanel panel) { gamePanel = panel; }

    public void update() {
        up    = keys[KeyEvent.VK_W];
        down  = keys[KeyEvent.VK_S];
        left  = keys[KeyEvent.VK_A];
        right = keys[KeyEvent.VK_D];
        run   = keys[KeyEvent.VK_SHIFT];
        attack = mouseAttack;

        swapPressed     = keys[KeyEvent.VK_RIGHT] && !swapConsumed;
        interactPressed = keys[KeyEvent.VK_E]     && !interactConsumed;
        usePressed      = keys[KeyEvent.VK_F]     && !useConsumed;

        if (keys[KeyEvent.VK_RIGHT]) swapConsumed     = true;
        if (keys[KeyEvent.VK_E])     interactConsumed = true;
        if (keys[KeyEvent.VK_F])     useConsumed      = true;

        if (!keys[KeyEvent.VK_RIGHT]) swapConsumed     = false;
        if (!keys[KeyEvent.VK_E])     interactConsumed = false;
        if (!keys[KeyEvent.VK_F])     useConsumed      = false;

        if (keys[KeyEvent.VK_I] && !infoConsumed) {
            infoConsumed = true;
            if (gamePanel != null) gamePanel.toggleShowControls();
        }
        if (!keys[KeyEvent.VK_I]) infoConsumed = false;
    }

    public boolean isUp()       { return up; }
    public boolean isDown()     { return down; }
    public boolean isLeft()     { return left; }
    public boolean isRight()    { return right; }
    public boolean isAttack()   { return attack; }
    public boolean isSwap()     { return swapPressed; }
    public boolean isInteract() { return interactPressed; }
    public boolean isUse()      { return usePressed; }
    public boolean isRun()      { return run; }

    private void toggleFullscreen() {
        if (gameFrame == null) return;
        gameFrame.dispose();
        if (isFullscreen) {
            gameFrame.setUndecorated(false);
            gameFrame.setExtendedState(JFrame.NORMAL);
            gameFrame.setSize(800, 600);
            gameFrame.setLocationRelativeTo(null);
        } else {
            gameFrame.setUndecorated(true);
            gameFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
        gameFrame.setVisible(true);
        isFullscreen = !isFullscreen;
        SwingUtilities.invokeLater(() -> {
            if (gameFrame.getContentPane().getComponentCount() > 0)
                gameFrame.getContentPane().getComponent(0).requestFocusInWindow();
        });
    }

    @Override public void keyTyped(KeyEvent e) {}

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
            if (gamePanel != null) {
                State s = gamePanel.getGameState();
                if      (s == State.PLAYING) gamePanel.setGameState(State.PAUSED);
                else if (s == State.PAUSED)  gamePanel.setGameState(State.PLAYING);
                else                         System.exit(0);
            } else System.exit(0);
            return;
        }
        if (e.getKeyCode() == KeyEvent.VK_F11) { toggleFullscreen(); return; }
        if (e.getKeyCode() < keys.length) keys[e.getKeyCode()] = true;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() < keys.length) keys[e.getKeyCode()] = false;
    }

    public MouseAdapter createMouseAdapter() {
        return new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { if (SwingUtilities.isRightMouseButton(e)) mouseAttack = true; }
            @Override public void mouseReleased(MouseEvent e) { if (SwingUtilities.isRightMouseButton(e)) mouseAttack = false; }
        };
    }
}
