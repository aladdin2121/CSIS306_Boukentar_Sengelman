package clueGame;

/*
 * Class: Board
 * 
 * Details:
 * The board creates a grid of type BoardCell and populates it from a .csv file
 * it calculates the adjacency of each cell
 * 
 * Authors: Alaa Eddine Boukentar Assefar
 * 			Sophie Sengelmann-Lipps
 * 
 * Start Date: 10/17/2026
 * 
 * Collaborators: None
 * 
 * Sources: None
 */

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Collection;
import java.util.Collections;
import java.util.Random;
import javax.swing.JOptionPane;
import javax.swing.Timer;

public class Board {

	private BoardCell[][] grid;
	private int numRows;
	private int numColumns;

	private String layoutConfigFile;
	private String setupConfigFile;

	private Map<Character, Room> roomMap;
	private Set<Character> roomInitials;

	private Set<BoardCell> targets;
	private Set<BoardCell> visited;

	private List<Player> players;
	private Set<Card> deck;
	private Solution answer;

	private int currentPlayerIndex = -1;
	private boolean humanTurnFinished = true;

	private boolean humanHasMovedThisTurn = false;
	private boolean gameOver = false;
	private Player lastDisprovingPlayer;

	private BoardPanel boardPanel;
	private GameControlPanel controlPanel;

	private KnownCardsPanel knownCardsPanel;
	private Map<Card, Color> seenCards = new HashMap<>();

	private static final Board theInstance = new Board();

	// die
	int roll;

	private Board() {
		super();

		this.targets = new HashSet<>();
		this.visited = new HashSet<>();
		this.roomMap = new HashMap<>();
		this.roomInitials = new HashSet<>();

		this.players = new ArrayList<>();
		this.deck = new HashSet<>();
		this.answer = Solution.getInstance();
	}

	public static Board getInstance() {
		return theInstance;
	}

	public void setConfigFiles(String csv, String txt) {
		this.layoutConfigFile = csv;
		this.setupConfigFile = txt;
	}

	public void initialize() {
		try {
			this.players.clear();
			this.deck.clear();
			this.seenCards.clear();

			this.currentPlayerIndex = -1;
			this.humanTurnFinished = true;
			this.humanHasMovedThisTurn = false;
			this.gameOver = false;
			this.lastDisprovingPlayer = null;

			loadSetupConfig();
			loadLayoutConfig();
			loadPlayers();
			dealCards();

			updateOccupiedCells();
		} catch (FileNotFoundException | BadConfigFormatException e) {
			System.err.println("Unable to initialize board: " + e.getMessage());
		}
	}

	public void loadSetupConfig() throws FileNotFoundException, BadConfigFormatException {

		this.roomMap.clear();
		this.roomInitials.clear();
		this.deck.clear();

		try (Scanner scan = new Scanner(new File("data", this.setupConfigFile))) {

			int lineNumber = 0;

			while (scan.hasNextLine()) {
				String line = scan.nextLine().trim();
				lineNumber++;

				if (line.isEmpty() || line.startsWith("//")) {
					continue;
				}

				String[] tokens = line.split(",", -1);

				for (int i = 0; i < tokens.length; i++) {
					tokens[i] = tokens[i].trim();
				}

				String type = tokens[0];

				if (type.equalsIgnoreCase("room") || type.equalsIgnoreCase("space")) {

					if (tokens.length != 3) {
						throw new BadConfigFormatException("Invalid setup entry on line " + lineNumber);
					}

					String name = tokens[1];
					String symbol = tokens[2];

					if (name.isEmpty() || symbol.length() != 1) {
						throw new BadConfigFormatException("Invalid setup entry on line " + lineNumber);
					}

					char initial = symbol.charAt(0);

					if (this.roomMap.containsKey(initial)) {
						throw new BadConfigFormatException("Duplicate setup symbol: " + initial);
					}

					this.roomMap.put(initial, new Room(name));

					if (type.equalsIgnoreCase("room")) {
						this.roomInitials.add(initial);
						this.deck.add(new Card(CardType.ROOM, name));
					}

				} else if (type.equalsIgnoreCase("person")) {

					if (tokens.length != 5 && tokens.length != 6) {
						throw new BadConfigFormatException("Invalid person entry on line " + lineNumber);
					}

					if (tokens[1].isEmpty() || tokens[2].isEmpty()) {
						throw new BadConfigFormatException("Invalid person entry on line " + lineNumber);
					}

					this.deck.add(new Card(CardType.PERSON, tokens[1]));

				} else if (type.equalsIgnoreCase("weapon")) {

					if (tokens.length != 2 || tokens[1].isEmpty()) {
						throw new BadConfigFormatException("Invalid weapon entry on line " + lineNumber);
					}

					this.deck.add(new Card(CardType.WEAPON, tokens[1]));

				} else {
					throw new BadConfigFormatException("Unknown setup entry type on line " + lineNumber);
				}
			}
		}

		if (this.roomMap.isEmpty()) {
			throw new BadConfigFormatException("The setup file contains no entries.");
		}
	}

	public void loadLayoutConfig() throws FileNotFoundException, BadConfigFormatException {

		List<String[]> layout = new ArrayList<>();

		try (Scanner scan = new Scanner(new File("data", this.layoutConfigFile))) {

			while (scan.hasNextLine()) {
				String line = scan.nextLine().trim();

				if (line.isEmpty()) {
					continue;
				}

				String[] tokens = line.split(",", -1);

				for (int col = 0; col < tokens.length; col++) {
					tokens[col] = tokens[col].trim();
				}

				layout.add(tokens);
			}
		}

		if (layout.isEmpty()) {
			throw new BadConfigFormatException("The layout file is empty.");
		}

		this.numRows = layout.size();
		this.numColumns = layout.get(0).length;

		if (this.numColumns == 0) {
			throw new BadConfigFormatException("The layout file has no columns.");
		}

		// Validate every row and cell before creating the grid.
		for (int row = 0; row < this.numRows; row++) {
			String[] tokens = layout.get(row);

			if (tokens.length != this.numColumns) {
				throw new BadConfigFormatException("Incorrect number of columns in row " + row);
			}

			for (int col = 0; col < this.numColumns; col++) {
				validateCellToken(tokens[col], row, col);
			}
		}

		this.targets.clear();
		this.visited.clear();

		for (Room room : this.roomMap.values()) {
			room.setCenterCell(null);
			room.setLabelCell(null);
		}

		this.grid = new BoardCell[this.numRows][this.numColumns];

		// Create and initialize every cell.
		for (int row = 0; row < this.numRows; row++) {
			for (int col = 0; col < this.numColumns; col++) {

				String token = layout.get(row)[col];
				char initial = token.charAt(0);

				BoardCell cell = new BoardCell(row, col);

				cell.setInitial(initial);
				cell.setRoom(this.roomInitials.contains(initial));
				cell.setEmpty(initial == 'X');
				cell.setIsDoorWay(false);

				if (token.length() == 2) {
					char marker = token.charAt(1);

					if (this.isDirectionMarker(marker)) {
						cell.setDirection(this.getDirection(marker));
						cell.setIsDoorWay(true);
					} else if (marker == '*') {
						cell.setRoomCenter(true);
						this.roomMap.get(initial).setCenterCell(cell);
					} else if (marker == '#') {
						cell.setLabel(true);
						this.roomMap.get(initial).setLabelCell(cell);
					} else {
						cell.setSecretPassage(marker);
					}
				}

				this.grid[row][col] = cell;
			}
		}

		calcAdjacencies();
	}

	private void validateCellToken(String token, int row, int col) throws BadConfigFormatException {

		if (token.isEmpty() || token.length() > 2) {
			throw new BadConfigFormatException("Invalid cell at row " + row + ", column " + col);
		}

		char initial = token.charAt(0);

		if (!roomMap.containsKey(initial)) {
			throw new BadConfigFormatException(
					"Unknown room or space symbol '" + initial + "' at row " + row + ", column " + col);
		}

		if (token.length() == 1) {
			return;
		}

		char marker = token.charAt(1);

		if (isDirectionMarker(marker)) {
			return;
		}

		if ((marker == '*' || marker == '#') && roomInitials.contains(initial)) {
			return;
		}

		// A second room initial represents a secret passage.
		if (roomInitials.contains(initial) && roomInitials.contains(marker)) {
			return;
		}

		throw new BadConfigFormatException("Invalid cell marker '" + marker + "' at row " + row + ", column " + col);
	}

	private boolean isDirectionMarker(char marker) {
		return marker == '^' || marker == 'v' || marker == '<' || marker == '>';
	}

	private DoorDirection getDirection(char marker) {
		switch (marker) {
		case '^':
			return DoorDirection.UP;
		case 'v':
			return DoorDirection.DOWN;
		case '<':
			return DoorDirection.LEFT;
		case '>':
			return DoorDirection.RIGHT;
		default:
			return DoorDirection.NONE;
		}
	}

	private void loadPlayers() throws FileNotFoundException, BadConfigFormatException {

		try (Scanner scan = new Scanner(new File("data", this.setupConfigFile))) {

			while (scan.hasNextLine()) {
				String line = scan.nextLine().trim();

				if (line.isEmpty() || line.startsWith("//")) {
					continue;
				}

				String[] tokens = line.split(",", -1);

				for (int i = 0; i < tokens.length; i++) {
					tokens[i] = tokens[i].trim();
				}

				if (!tokens[0].equalsIgnoreCase("person")) {
					continue;
				}

				String name = tokens[1];
				Color color = getColor(tokens[2]);

				boolean human;
				int row;
				int col;

				if (tokens.length == 6) {
					if (tokens[3].equalsIgnoreCase("human")) {
						human = true;
					} else if (tokens[3].equalsIgnoreCase("com") || tokens[3].equalsIgnoreCase("computer")) {
						human = false;
					} else {
						throw new BadConfigFormatException("Invalid player type for " + name);
					}

					row = Integer.parseInt(tokens[4]);
					col = Integer.parseInt(tokens[5]);

				} else if (tokens.length == 5) {
					// If no player type is provided, the first player is human.
					human = this.players.isEmpty();

					row = Integer.parseInt(tokens[3]);
					col = Integer.parseInt(tokens[4]);

				} else {
					throw new BadConfigFormatException("Invalid person entry for " + name);
				}

				if (row < 0 || row >= this.numRows || col < 0 || col >= this.numColumns) {
					throw new BadConfigFormatException("Invalid starting position for " + name);
				}

				BoardCell location = this.grid[row][col];

				if (human) {
					this.players.add(new HumanPlayer(name, color, location));
				} else {
					this.players.add(new ComputerPlayer(name, color, location));
				}
			}
		}

		if (!this.players.isEmpty()) {
			int humanCount = 0;

			for (Player player : this.players) {
				if (player.isHuman()) {
					humanCount++;
				}
			}

			if (this.players.size() != 6 || humanCount != 1) {
				throw new BadConfigFormatException(
						"The setup file must contain six players and exactly one human player.");
			}
		}
	}

	private Color getColor(String color) throws BadConfigFormatException {
		switch (color.toLowerCase()) {
		case "pink":
			return Color.PINK;
		case "red":
			return Color.RED;
		case "yellow":
			return Color.YELLOW;
		case "white":
			return Color.WHITE;
		case "green":
			return Color.GREEN;
		case "blue":
			return Color.BLUE;
		default:
			throw new BadConfigFormatException("Invalid player color: " + color);
		}
	}

	private void dealCards() throws BadConfigFormatException {

		// Older setup files used for the board tests do not contain players or weapons.
		if (this.players.isEmpty()) {
			return;
		}

		int roomCount = 0;
		int personCount = 0;
		int weaponCount = 0;

		for (Card card : this.deck) {
			if (card.getType() == CardType.ROOM) {
				roomCount++;
			} else if (card.getType() == CardType.PERSON) {
				personCount++;
			} else if (card.getType() == CardType.WEAPON) {
				weaponCount++;
			}
		}

		if (roomCount != 9 || personCount != 6 || weaponCount != 6) {
			throw new BadConfigFormatException("The deck must contain nine rooms, six people, and six weapons.");
		}

		List<Card> cards = new ArrayList<>(this.deck);
		Collections.shuffle(cards);

		Card room = null;
		Card person = null;
		Card weapon = null;

		for (Card card : cards) {
			if (card.getType() == CardType.ROOM && room == null) {
				room = card;
			} else if (card.getType() == CardType.PERSON && person == null) {
				person = card;
			} else if (card.getType() == CardType.WEAPON && weapon == null) {
				weapon = card;
			}
		}

		if (room == null || person == null || weapon == null) {
			throw new BadConfigFormatException("Unable to select the solution cards.");
		}

		this.answer.setSolution(room, person, weapon);

		cards.remove(room);
		cards.remove(person);
		cards.remove(weapon);

		int playerIndex = 0;

		for (Card card : cards) {
			this.players.get(playerIndex).updateHand(card);
			playerIndex++;

			if (playerIndex == this.players.size()) {
				playerIndex = 0;
			}
		}
	}

	private void calcAdjacencies() {
		for (int row = 0; row < numRows; row++) {
			for (int col = 0; col < numColumns; col++) {

				BoardCell cell = grid[row][col];
				// if the cell is X then it is skipped

				if (cell.isEmpty()) {
					continue;
				}
				// if it is a room cell and not a secret passage we skip. Room center is
				// calculated with doorway and secret passage

				if (cell.isRoom() && !cell.isSecretPass()) {
					continue;
				}
				// if it is a secret pass then we find the room center of the corresponding
				// room and we update the current room center adjacent list and the
				// other room center adjacent list
				if (cell.isSecretPass()) {

					BoardCell current = roomMap.get(cell.getInitial()).getCenterCell();
					BoardCell destination = roomMap.get(cell.getSecretPassage()).getCenterCell();

					current.addAdj(destination);
					destination.addAdj(current);

				}
				// if it is a doorway, then the adjacent cell is the room center of the room
				// and walkways
				else if (cell.isDoorway()) {
					BoardCell roomCell;
					if (cell.getDoorDirection() == DoorDirection.UP) {
						roomCell = grid[row - 1][col];

					} else if (cell.getDoorDirection() == DoorDirection.DOWN) {
						roomCell = grid[row + 1][col];

					} else if (cell.getDoorDirection() == DoorDirection.LEFT) {
						roomCell = grid[row][col - 1];

					} else {
						roomCell = grid[row][col + 1];

					}

					if (roomInitials.contains(roomCell.getInitial())) {
						BoardCell roomCenter = roomMap.get(roomCell.getInitial()).getCenterCell();

						if (roomCenter != null) {
							cell.addAdj(roomCenter);
							roomCenter.addAdj(cell);
							walkWayAdjCalc(row, col, cell);
						}
					}

				}

				// case of walkways cells
				else if (cell.getInitial() == 'W') {
					walkWayAdjCalc(row, col, cell);
				}
			}
		}
	}

	private void walkWayAdjCalc(int row, int col, BoardCell cell) {
		if (row > 0 && grid[row - 1][col].getInitial() == 'W') {
			cell.addAdj(grid[row - 1][col]);
		}

		if (row < numRows - 1 && grid[row + 1][col].getInitial() == 'W') {
			cell.addAdj(grid[row + 1][col]);
		}

		if (col > 0 && grid[row][col - 1].getInitial() == 'W') {
			cell.addAdj(grid[row][col - 1]);
		}

		if (col < numColumns - 1 && grid[row][col + 1].getInitial() == 'W') {
			cell.addAdj(grid[row][col + 1]);
		}
	}

	public void calcTargets(BoardCell start, int length) {
		targets.clear();
		visited.clear();

		if (start == null || length < 0) {
			return;
		}

		visited.add(start);
		findTargets(start, length);
		visited.clear();
	}

	private void findTargets(BoardCell current, int stepsRemaining) {

		if (stepsRemaining == 0) {
			targets.add(current);
			return;
		}

		for (BoardCell next : current.getAdjList()) {

			if (visited.contains(next) || (next.getOccupied() && !next.isRoom())) {
				continue;
			}

			visited.add(next);

			if (next.isRoom() || stepsRemaining == 1) {
				targets.add(next);
			} else {
				findTargets(next, stepsRemaining - 1);
			}

			visited.remove(next);
		}
	}

	// Check whether an accusation matches the solution.
	public boolean checkAccusation(Solution accusation) {

		if (accusation == null) {
			return false;
		}

		boolean correct = accusation.getRoom().equals(answer.getRoom())
				&& accusation.getPerson().equals(answer.getPerson())
				&& accusation.getWeapon().equals(answer.getWeapon());

		return correct;
	}

	// Check whether another player can disprove a suggestion.
	public Card handleSuggestion(int suggestingPlayerIndex, Solution suggestion) {

		int numberOfPlayers = players.size();

		if (suggestion == null || suggestingPlayerIndex < 0 || suggestingPlayerIndex >= numberOfPlayers) {
			return null;
		}
		Player suggester = players.get(suggestingPlayerIndex);

		// Start with the player after the suggesting player.
		for (int i = 1; i < numberOfPlayers; i++) {

			int currentIndex = (suggestingPlayerIndex + i) % numberOfPlayers;

			Player currentPlayer = players.get(currentIndex);

			Card disprovingCard = currentPlayer.disproveSuggestion(suggestion);

			if (disprovingCard != null) {
				lastDisprovingPlayer = currentPlayer;

				// The suggesting player learns the card that disproved the suggestion.
				suggester.updateSeen(disprovingCard);

				if (suggester.isHuman()) {
					seenCards.put(disprovingCard, currentPlayer.getColor());
					suggester.updateSeen(disprovingCard);
				}

				return disprovingCard;
			}
		}

		return null;
	}

	// Start the first player's turn.
	public void startGame() {

		if (players.isEmpty() || gameOver) {
			return;
		}

		currentPlayerIndex = 0;

		// Start with the human player.
		for (int i = 0; i < players.size(); i++) {
			if (players.get(i).isHuman()) {
				currentPlayerIndex = i;
				break;
			}
		}
		updateOccupiedCells();
		processCurrentTurn();
	}

	// Advance to the next player.
	public void nextPlayer() {

		if (gameOver) {
			return;
		}

		if (currentPlayerIndex < 0) {
			startGame();
			return;
		}

		Player currentPlayer = players.get(currentPlayerIndex);

		// Make sure the human player has finished moving.
		if (currentPlayer.isHuman() && !humanTurnFinished) {

			JOptionPane.showMessageDialog(boardPanel, "Please select a valid target before ending your turn.");

			return;
		}

		// Advance to the next player.
		currentPlayerIndex++;

		if (currentPlayerIndex >= players.size()) {
			currentPlayerIndex = 0;
		}
		
		
		processCurrentTurn();
		
	}

	// Process the current player's turn.
	private void processCurrentTurn() {

		if (gameOver) {
			return;
		}

		Player currentPlayer = players.get(currentPlayerIndex);

		// Roll the die.
		roll = new Random().nextInt(6) + 1;

		// Update the control panel.
		if (controlPanel != null) {
			controlPanel.setTurn(currentPlayer, roll);
		}

		// Check whether the computer should make an accusation.
		if (currentPlayer instanceof ComputerPlayer) {

			ComputerPlayer computer = (ComputerPlayer) currentPlayer;

			if (computer.getPendingAccusation() != null) {

				Solution accusation = computer.getPendingAccusation();

				computer.setPendingAccusation(null);

				finishAccusation(currentPlayer, accusation);
				return;
			}
		}

		// Calculate the possible movement targets.
		calcTargets(currentPlayer.getLocation(), roll);

		// A player moved by suggestion may choose to stay in the room.
		if (currentPlayer.wasMovedBySuggestion() && currentPlayer.getLocation() != null
				&& currentPlayer.getLocation().isRoom()) {

			targets.add(currentPlayer.getLocation());
		}

		// Highlight all possible targets.
		updateTargetHighlights();

		// Handle the human player's turn.
		if (currentPlayer.isHuman()) {

			humanTurnFinished = targets.isEmpty();
			humanHasMovedThisTurn = false;

			if (targets.isEmpty()) {

				clearTargetHighlights();

				JOptionPane.showMessageDialog(boardPanel,
						"There are no available moves. You may still make an accusation or press NEXT!");
			}

		}

		// Handle the computer player's turn.
		else {

			humanTurnFinished = true;

			if (!targets.isEmpty()) {

				ComputerPlayer computer = (ComputerPlayer) currentPlayer;

				BoardCell selectedTarget = computer.selectTarget(targets);

				if (selectedTarget != null) {

					movePlayer(currentPlayer, selectedTarget);

					// Remove the movement highlights.
					clearTargetHighlights();

					// Make a suggestion if the computer entered or stayed in a room.
					if (selectedTarget.isRoom()) {

						Solution suggestion = computer.createSuggestion();

						if (suggestion != null) {
							processSuggestion(currentPlayer, suggestion);
						}
					}
				}

			} else {
				clearTargetHighlights();
			}
		}

		// Redraw the board.
		if (boardPanel != null) {
			boardPanel.repaint();
		}
	}

	// Mark all available movement targets on the board.
	private void updateTargetHighlights() {

		for (int row = 0; row < numRows; row++) {
			for (int col = 0; col < numColumns; col++) {
				grid[row][col].setTarget(false);
			}
		}

		for (BoardCell cell : targets) {
			cell.setTarget(true);

		}
	}

	// Remove all movement target highlights.
	private void clearTargetHighlights() {

		for (int row = 0; row < numRows; row++) {
			for (int col = 0; col < numColumns; col++) {
				grid[row][col].setTarget(false);
			}
		}

		targets.clear();
	}

	// Move a player to a selected board cell.
	private void movePlayer(Player player, BoardCell destination) {

		if (destination == null) {
			return;
		}

		player.setLocation(destination);

		player.setMovedBySuggestion(false);

		// Update which walkway cells are occupied.
		updateOccupiedCells();

		// A human player's movement is now finished.
		if (player.isHuman()) {
			humanTurnFinished = true;
			humanHasMovedThisTurn = true;
		}
	}

	// Move the person named in a suggestion to the suggested room.
	private void moveSuggestedPerson(Solution suggestion) {

		Card personCard = suggestion.getPerson();
		Card roomCard = suggestion.getRoom();

		Room suggestedRoom = null;

		// Find the room named in the suggestion.
		for (Room room : roomMap.values()) {
			if (room.getName().equals(roomCard.getCardName())) {
				suggestedRoom = room;
				break;
			}
		}

		if (suggestedRoom == null || suggestedRoom.getCenterCell() == null) {
			return;
		}

		// Find the player named in the suggestion.
		for (Player player : players) {

			if (player.getName().equals(personCard.getCardName())) {

				player.setLocation(suggestedRoom.getCenterCell());

				// Allow this player to stay in the room on their next turn.
				player.setMovedBySuggestion(true);

				break;
			}
		}

		updateOccupiedCells();

		if (boardPanel != null) {
			boardPanel.repaint();
		}
	}

	// Process a suggestion and display its result.
	private void processSuggestion(Player suggester, Solution suggestion) {

		// Move the suggested person to the suggested room.
		moveSuggestedPerson(suggestion);

		// Check whether another player can disprove the suggestion.
		int suggestingPlayerIndex = players.indexOf(suggester);

		Card disprovingCard = handleSuggestion(suggestingPlayerIndex, suggestion);

		Player disprovingPlayer = getLastDisprovingPlayer();

		// Display the suggestion in the control panel.
		String guessText = suggestion.getPerson().getCardName() + ", " + suggestion.getRoom().getCardName() + ", "
				+ suggestion.getWeapon().getCardName();

		if (controlPanel != null) {
			controlPanel.setGuess(guessText);
		}

		// Display the result of the suggestion.
		String result;

		if (disprovingCard == null) {
			result = "No new clue";
		}

		else if (suggester.isHuman()) {
			result = disprovingPlayer.getName() + " showed " + disprovingCard.getCardName();
		}

		else {
			result = "Suggestion disproved by " + disprovingPlayer.getName();
		}

		if (controlPanel != null) {
			controlPanel.setGuessResult(result);
		}

		// If the computer's suggestion was not disproved,
		// it may have solved the mystery.
		if (suggester instanceof ComputerPlayer) {

			ComputerPlayer computer = (ComputerPlayer) suggester;

			if (disprovingCard == null && !computer.getHand().contains(suggestion.getRoom())
					&& !computer.getSeenCards().contains(suggestion.getRoom())) {

				computer.setPendingAccusation(suggestion);
			} else {
				computer.setPendingAccusation(null);
			}
		}

		refreshKnownCards();

		if (boardPanel != null) {
			boardPanel.repaint();
		}
	}

	// Update the occupied status of the board cells.
	private void updateOccupiedCells() {

		// Clear the previous occupied status.
		for (int row = 0; row < numRows; row++) {
			for (int col = 0; col < numColumns; col++) {
				grid[row][col].setOccupied(false);
			}
		}

		// Mark the walkway cells occupied by players.
		for (Player player : players) {

			BoardCell location = player.getLocation();

			if (location != null && !location.isRoom()) {
				location.setOccupied(true);
			}
		}
	}

	public Player getHumanPlayer() {

		for (Player player : players) {
			if (player.isHuman()) {
				return player;
			}
		}

		return null;
	}

	//
	public void handleBoardClick(int row, int col) {

		if (gameOver || currentPlayerIndex < 0 || row < 0 || row >= numRows || col < 0 || col >= numColumns) {
			return;
		}

		Player current = players.get(currentPlayerIndex);

		// if it is not the human's turn, ignore clicks
		if (!current.isHuman() || humanTurnFinished) {
			JOptionPane.showMessageDialog(boardPanel, "It is not time to move.");
			return;
		}

		BoardCell clicked = grid[row][col];

		// clicking any cell in a room selects that room's center
		if (clicked.isRoom()) {
			Room room = getRoom(clicked);
			if (room != null && room.getCenterCell() != null) {
				clicked = room.getCenterCell();
			}
		}

		// invalid target
		if (!targets.contains(clicked)) {
			JOptionPane.showMessageDialog(boardPanel, "That is not a valid target. Please try again.");
			return;
		}

		// valid target
		movePlayer(current, clicked);
		clearTargetHighlights();

		if (boardPanel != null) {
			boardPanel.repaint();
		}

		// the player is now in a room, so they may make a suggestion
		if (clicked.isRoom()) {
			showSuggestionDialog(getRoom(clicked).getName());
		}
	}

	// Set the board panel.
	public void setBoardPanel(BoardPanel panel) {
		this.boardPanel = panel;
	}

	// Set the game control panel.
	public void setControlPanel(GameControlPanel panel) {
		this.controlPanel = panel;
	}

	public Room getRoom(char initial) {
		return this.roomMap.get(initial);
	}

	public Room getRoom(BoardCell cell) {
		if (cell == null) {
			return null;
		}

		return this.roomMap.get(cell.getInitial());
	}

	public BoardCell getCell(int row, int col) {
		return this.grid[row][col];
	}

	public Set<BoardCell> getTargets() {
		return this.targets;
	}

	public int getNumRows() {
		return this.numRows;
	}

	public int getNumColumns() {
		return this.numColumns;
	}

	public Set<BoardCell> getAdjList(int row, int col) {
		return this.grid[row][col].getAdjList();
	}

	public Collection<Player> getPlayers() {
		return players;
	}

	public Collection<Card> getDeck() {
		return deck;
	}

	public Solution getAnswer() {
		return answer;
	}

	public BoardCell[][] getBoardGrid() {
		return this.grid;
	}

	public int getRoll() {
		return this.roll;
	}

	public Player getLastDisprovingPlayer() {
		return this.lastDisprovingPlayer;
	}

	public void setKnownCardsPanel(KnownCardsPanel panel) {
		this.knownCardsPanel = panel;
	}

	public void refreshKnownCards() {
		Player human = getHumanPlayer();

		if (knownCardsPanel != null && human != null) {
			knownCardsPanel.refresh(human.getHand(), seenCards);
		}
	}

	// suggestion message dialog
	public void showSuggestionDialog(String roomName) {

		if (gameOver) {
			return;
		}

		suggestionDialog suggestion = new suggestionDialog();
		Set<Card> person = new HashSet<>();
		Set<Card> weapon = new HashSet<>();
		Card roomCard = null;

		for (Card card : deck) {
			if (card.getType() == CardType.PERSON) {
				person.add(card);
			} else if (card.getType() == CardType.WEAPON) {
				weapon.add(card);
			} else if (card.getType() == CardType.ROOM && card.getCardName().equals(roomName)) {
				roomCard = card;
			}
		}

		if (roomCard == null) {
			return;
		}

		suggestion.setPersonWeaponBox(person, weapon);
		suggestion.setCurrentRoom(roomName);
		suggestion.showMessage();

		if (suggestion.isSubmitted()) {
			Solution solution = new Solution(roomCard, suggestion.getSelectedPerson(), suggestion.getSelectedWeapon());

			Player human = players.get(currentPlayerIndex);
			processSuggestion(human, solution);
		}
	}

	// accusation message dialog
	public void showAccusationDialog() {

		if (gameOver || currentPlayerIndex < 0) {
			return;
		}

		// only the human player may accuse, and only before finishing their turn
		Player current = players.get(currentPlayerIndex);
		if (!current.isHuman() || humanTurnFinished) {
			JOptionPane.showMessageDialog(boardPanel, "It is not your turn to make an accusation.");
			return;
		}

		AccusationDialog accus = new AccusationDialog();

		Set<Card> rooms = new HashSet<>();
		Set<Card> people = new HashSet<>();
		Set<Card> weapons = new HashSet<>();

		for (Card card : deck) {
			if (card.getType() == CardType.ROOM) {
				rooms.add(card);
			} else if (card.getType() == CardType.PERSON) {
				people.add(card);
			} else if (card.getType() == CardType.WEAPON) {
				weapons.add(card);
			}
		}

		accus.setRoom(rooms);
		accus.setPerson(people);
		accus.setWeapon(weapons);
		accus.setMessage();

		if (!accus.isSubmitted()) {
			return;
		}

		Solution accusation = new Solution(accus.getSelectedRoom(), accus.getSelectedPerson(),
				accus.getSelectedWeapon());

		finishAccusation(current, accusation);
	}

	// Check an accusation and end the game.
	private void finishAccusation(Player accuser, Solution accusation) {

		boolean correct = checkAccusation(accusation);

		String accusationText = accusation.getPerson().getCardName() + " in the " + accusation.getRoom().getCardName()
				+ " with the " + accusation.getWeapon().getCardName();

		String message;

		if (accuser.isHuman()) {
		    if (correct) {
		        message = "You accused " + accusationText + ".\nCorrect! You win!";
		    } else {
		        message = "You accused " + accusationText + ".\nIncorrect! You lose.";
		    }
		} else {
		    if (correct) {
		        message = accuser.getName() + " accused " + accusationText
		                + ".\nCorrect! " + accuser.getName() + " wins. You lose!";
		    } else {
		        message = accuser.getName() + " accused " + accusationText
		                + ".\nIncorrect! " + accuser.getName() + " is out of the game.";
		    }
		}

		// Display the result and reveal the actual solution.
		String answerText = "\nThe solution was " + answer.getPerson().getCardName() + " in the "
				+ answer.getRoom().getCardName() + " with the " + answer.getWeapon().getCardName() + ".";

		JOptionPane.showMessageDialog(boardPanel, message + answerText);

		// End the game.
		gameOver = true;
		humanTurnFinished = true;

		clearTargetHighlights();

		if (controlPanel != null) {
			controlPanel.setGameOver();
		}

		if (boardPanel != null) {
			boardPanel.repaint();
		}
	}

}
