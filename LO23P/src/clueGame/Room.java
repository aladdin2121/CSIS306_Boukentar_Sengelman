package clueGame;

/*
 * Class: Room
 * 
 * Details:
 * keeps trcuk of rooms and their center cell and label cell
 * 
 * Authors: Alaa Eddine Boukentar Assefar
 * 			
 * 
 * Start Date: 10/25/2026
 * 
 * Collaborators: None
 * 
 * Sources: None
 */


public class Room {

	

	private String name;
	private BoardCell centerCell;
	private BoardCell labelCell;

	public Room (String name) {
		this.name = name;
	}

	public String getName() {
		return this.name;
	}

	public BoardCell getCenterCell() {
		return this.centerCell;
	}

	public void setCenterCell(BoardCell centerCell) {
		this.centerCell = centerCell;
	}

	public BoardCell getLabelCell() {
		return this.labelCell;
	}

	public void setLabelCell(BoardCell labelCell) {
		this.labelCell = labelCell;
	}
	@Override
	public String toString() {
		return name;
	}
}
