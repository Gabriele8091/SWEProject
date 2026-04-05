import java.awt.event.*;
import javax.swing.SwingUtilities;

class InputListener implements KeyListener {

    private final InputHandler inputHandler;
    private final boolean[] keys = new boolean[256];

    InputListener(InputHandler inputHandler) {
        this.inputHandler = inputHandler;
    }

    public void update() {
        inputHandler.setIsUp(keys[KeyEvent.VK_W]);
        inputHandler.setDown(keys[KeyEvent.VK_S]);
        inputHandler.setLeft(keys[KeyEvent.VK_A]);
        inputHandler.setRight(keys[KeyEvent.VK_D]);
        // Supporta sia SHIFT (hint UI) sia R (compatibilita con vecchio binding)
        inputHandler.setRun(keys[KeyEvent.VK_SHIFT]);

        inputHandler.setAttack(inputHandler.isMouseAttack());

        inputHandler.setSwapPressed(keys[KeyEvent.VK_RIGHT] && !inputHandler.isSwapConsumed());
        inputHandler.setInteract(keys[KeyEvent.VK_E] && !inputHandler.isInteractConsumed());
        inputHandler.setUse(keys[KeyEvent.VK_F] && !inputHandler.isUseConsumed());

        if (!keys[KeyEvent.VK_RIGHT]) inputHandler.setSwapConsumed(false);
        if (!keys[KeyEvent.VK_E]) inputHandler.setInteractConsumed(false);
        if (!keys[KeyEvent.VK_F]) inputHandler.setUseConsumed(false);

        if (keys[KeyEvent.VK_I] && !inputHandler.isInfoConsumed()) {
            inputHandler.setInfoConsumed(true);
            inputHandler.toggleShowControls();
        }
        if (!keys[KeyEvent.VK_I]) inputHandler.setInfoConsumed(false);

        // Window commands are edge-triggered in GameLoop via consumed flags.
        inputHandler.setPausePressed(keys[KeyEvent.VK_ESCAPE]);
        if (!keys[KeyEvent.VK_ESCAPE]) inputHandler.setPauseConsumed(false);

        inputHandler.setFullscreenTogglePressed(keys[KeyEvent.VK_F11]);
        if (!keys[KeyEvent.VK_F11]) inputHandler.setFullscreenToggleConsumed(false);
    }

    InputHandler getInputHandler() {
        return inputHandler;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() < keys.length) {
            keys[e.getKeyCode()] = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() < keys.length) {
            keys[e.getKeyCode()] = false;
        }
    }

    public MouseAdapter createMouseAdapter() {
        return new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) inputHandler.setMouseAttack(true);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) inputHandler.setMouseAttack(false);
            }
        };
    }
}
