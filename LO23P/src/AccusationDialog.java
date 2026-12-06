
/*
 * Class: AccusationDialog
 *
 * Details:
 * it creates accusation dialog window
 *
 * Authors: Alaa Eddine Boukentar Assefar
 *          Sophie Sengelman-Lipps
 *
 * Start Date: 12/04/2026
 *
 * Collaborators: None
 *
 * Sources: None
 */
import java.awt.GridLayout;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
	
public class AccusationDialog extends JDialog{
	
	JPanel accusationPanel;

	//fields for labels
	JLabel room;
	JLabel person;
	JLabel weapon;

	//buttons
	JButton submit;
	JButton cancel;

	//combo boxes
	JComboBox<Room> roomBox;
	JComboBox<Card> personBox;
	JComboBox<Card> weaponBox;

	//constructor. It sets and initialize all the layout variables except roomBox, personBox, weaponBox that needs to be loaded from board.java
	public AccusationDialog(){
		
		setTitle("Make a Accusation");
		room = new JLabel("Room");
		person = new JLabel ("Person");
		weapon = new JLabel ("Weapon");
		
		roomBox = new JComboBox();
		personBox = new JComboBox();
		weaponBox = new JComboBox();
						
		submit = new JButton("Submit");
		
		cancel = new JButton("Cancel");
		cancel.addActionListener(e -> dispose());
		
				
		setModal(true);
		
		
			
		accusationPanel = new JPanel(new GridLayout(4,2));
		
		accusationPanel.add(room );
		accusationPanel.add(roomBox);
		accusationPanel.add(person);
		accusationPanel.add(personBox);
		accusationPanel.add(weapon);
		accusationPanel.add(weaponBox);
		accusationPanel.add(submit);
		accusationPanel.add(cancel);
		
		
		add(accusationPanel);
		
		
		pack();
		
	}
	//setter for roomBox
	public void setRoom(Set<Room> room){
		for(Room r: room) {
			roomBox.addItem(r);
		}
	}
	//Setter for personBox
	public void setPerson(Set<Card> person){
		for(Card personCard: person) {
			personBox.addItem(personCard);
		}
	}
	//setter for weaponBox
	public void setWeapon(Set<Card> card){
		for(Card weaponCard: card) {
			weaponBox.addItem(weaponCard);
		}
	}
	//method to show the message when you click accusation button

	public void setMessage(){
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
	}


}
