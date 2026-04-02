import javax.swing.JFrame;
import javax.swing.SwingUtilities;

class InputHandler {
    private final boolean[] keys = new boolean[256];
    private boolean up, down, left, right, run;
    private boolean mouseAttack, attack;
    private boolean swapPressed, interactPressed, usePressed;
    private boolean swapConsumed, interactConsumed, useConsumed;
    private boolean infoConsumed;
    private boolean pausePressed;
    private boolean pauseConsumed;
    private boolean fullscreenTogglePressed;
    private boolean fullscreenToggleConsumed;
    private JFrame gameFrame;
    private GamePanel gamePanel;
    private boolean isFullscreen = true;

    public void setGameFrame(JFrame frame) { gameFrame = frame; }
    public void setGamePanel(GamePanel panel) { gamePanel = panel; }

    public boolean isUp()       { return up; }
    public boolean isDown()     { return down; }
    public boolean isLeft()     { return left; }
    public boolean isRight()    { return right; }
    public boolean isAttack()   { return attack; }
    public boolean isSwap()     { return swapPressed; }
    public boolean isInteract() { return interactPressed; }
    public boolean isUse()      { return usePressed; }
    public boolean isRun()      { return run; }
    public boolean isPausePressed() { return pausePressed; }
    public boolean isFullscreenTogglePressed() { return fullscreenTogglePressed; }

    public void toggle() {
        toggleFullscreen();
    }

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

    public void toggleShowControls(){
        if (gamePanel != null) gamePanel.toggleShowControls();
    }

   public void setMouseAttack(boolean b) {this.mouseAttack=b;}
   public void setSwapConsumed(boolean b) {this.swapConsumed=b;}
   public void setSwapPressed(boolean b) {this.swapPressed=b;}
   public void setInteractConsumed(boolean b) {this.interactConsumed=b;}
   public void setUseConsumed(boolean b) {this.useConsumed=b;}
   public void setInfoConsumed(boolean b) {this.infoConsumed=b;}
   public void setPausePressed(boolean b) {this.pausePressed=b;}
   public void setPauseConsumed(boolean b) {this.pauseConsumed=b;}
   public void setFullscreenTogglePressed(boolean b) {this.fullscreenTogglePressed = b;}
   public void setFullscreenToggleConsumed(boolean b) {this.fullscreenToggleConsumed = b;}
   public void setFullscreen(boolean b) {this.isFullscreen=b;}
   public void setIsUp(boolean b) {this.up=b;}
   public void setDown(boolean b) {this.down=b;}
   public void setLeft(boolean b) {this.left=b;}
   public void setRight(boolean b) {this.right=b;}
   public void setRun(boolean b) {this.run=b;}
   public void setInteract(boolean b){this.interactPressed=b;}
   public void setUse(boolean b){this.usePressed=b;}
   public void setAttack(boolean b){this.attack=b;}
   public void setSwap(boolean b){this.swapPressed=b;}

   public boolean isSwapConsumed() {return this.swapConsumed;}
   public boolean isInteractConsumed() {return this.interactConsumed;}
     public boolean isUseConsumed() {return this.useConsumed;}
     public boolean isMouseAttack() {return mouseAttack;}
     public boolean isInfoConsumed() {return this.infoConsumed;}
    public boolean isPauseConsumed() { return pauseConsumed; }
    public boolean isFullscreenToggleConsumed() { return fullscreenToggleConsumed; }
}
