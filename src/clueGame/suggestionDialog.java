package clueGame;

/*
 * Class: SuggestionDialog
 *
 * Details:
 * it creates the suggestion dialog window
 *
 * Authors: Alaa Eddine Boukentar Assefar
 *          Sophie Sengelman-Lipps
 *
 * Start Date: 11/23/2026
 *
 * Collaborators: None
 *
 * Sources: None
 */

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class suggestionDialog extends JDialog {
	
	
	JLabel currentRoom;
	JLabel person;
	JTextField currentRoomField;
	JLabel weapon;
	JButton submit;
	JButton cancel;	
	JPanel suggestionPanel;
	JComboBox<Card> personBox;
	JComboBox<Card> weaponBox;
	
	private boolean submitted = false;
	
	public suggestionDialog() {
		
	setTitle("Make a Suggestion");
	currentRoom = new JLabel("Current room");
	person = new JLabel ("Person");
	weapon = new JLabel ("Weapon");
	
	currentRoomField = new JTextField();
	currentRoomField.setEditable(false);
	personBox = new JComboBox();
	weaponBox = new JComboBox();
	
	
	
	submit = new JButton("Submit");
	submit.addActionListener(e -> {
		submitted = true;
		dispose();
	});
	
	cancel = new JButton("Cancel");
	cancel.addActionListener(e -> dispose());
	
	
	
	setModal(true);
	setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
	
	
		
	suggestionPanel = new JPanel(new GridLayout(4,2));
	
	suggestionPanel.add(currentRoom );
	suggestionPanel.add(currentRoomField);
	suggestionPanel.add(person);
	suggestionPanel.add(personBox);
	suggestionPanel.add(weapon);
	suggestionPanel.add(weaponBox);
	suggestionPanel.add(submit);
	suggestionPanel.add(cancel);
	
	add(suggestionPanel);
	
	
	pack();
	
	
	
	}
	public void setCurrentRoom(String room) {
		currentRoomField.setText(room);
	}
	public void setPersonWeaponBox(Set<Card> personCards, Set<Card> weaponCards) {
		for(Card card: personCards) {
			personBox.addItem(card);
		}
		for(Card card: weaponCards) {
			weaponBox.addItem(card);
		}
		
		
	}
	public boolean isSubmitted() {
        return submitted;
    }

    public Card getSelectedPerson() {
        return (Card) personBox.getSelectedItem();
    }

    public Card getSelectedWeapon() {
        return (Card) weaponBox.getSelectedItem();
    }
    public String getCurrentRoom() {
    	return currentRoomField.getText();
    }

	public void showMessage() {
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
	}
	
	
	

}
