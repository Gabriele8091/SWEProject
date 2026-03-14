class WordlHooks {
	World world;
	GamePanel gamePanel;
	WordlHooks(World world, GamePanel gamePanel) {
		this.world = world;
		this.gamePanel = gamePanel;

	}
	public void addSingleItemChest(int x, int y, Item item) {
		Chest chest=world.addSinleItemChest(x,y,item);
		gamePanel.setBossLoot(chest);

	}
	public void setGameState(State gameState) {
		if (gamePanel != null) gamePanel.setGameState(gameState);
	}
}