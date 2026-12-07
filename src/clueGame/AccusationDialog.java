package clueGame;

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

public class AccusationDialog extends JDialog {

	private JPanel accusationPanel;

	private JLabel room;
	private JLabel person;
	private JLabel weapon;

	private JButton submit;
	private JButton cancel;

	private JComboBox<Card> roomBox;
	private JComboBox<Card> personBox;
	private JComboBox<Card> weaponBox;

	private boolean submitted = false;

	// The combo boxes are loaded from Board using the setters below.
	public AccusationDialog() {

		setTitle("Make an Accusation");

		room = new JLabel("Room");
		person = new JLabel("Person");
		weapon = new JLabel("Weapon");

		roomBox = new JComboBox<>();
		personBox = new JComboBox<>();
		weaponBox = new JComboBox<>();

		submit = new JButton("Submit");
		submit.addActionListener(e -> {
			submitted = true;
			dispose();
		});

		cancel = new JButton("Cancel");
		cancel.addActionListener(e -> dispose());

		setModal(true);
		setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

		accusationPanel = new JPanel(new GridLayout(4, 2));
		accusationPanel.add(room);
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

	public void setRoom(Set<Card> rooms) {
		for (Card card : rooms) {
			roomBox.addItem(card);
		}
	}

	public void setPerson(Set<Card> people) {
		for (Card card : people) {
			personBox.addItem(card);
		}
	}

	public void setWeapon(Set<Card> weapons) {
		for (Card card : weapons) {
			weaponBox.addItem(card);
		}
	}

	public boolean isSubmitted() {
		return submitted;
	}

	public Card getSelectedRoom() {
		return (Card) roomBox.getSelectedItem();
	}

	public Card getSelectedPerson() {
		return (Card) personBox.getSelectedItem();
	}

	public Card getSelectedWeapon() {
		return (Card) weaponBox.getSelectedItem();
	}

	public void setMessage() {
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
	}
}