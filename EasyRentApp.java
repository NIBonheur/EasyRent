import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

public class EasyRentApp extends JFrame {
    private JLabel userStatusLabel;
    private JButton authActionButton;
    private JPanel listingsContainer;
    private JPanel myAssetsContainer;
    private JTabbedPane tabbedPane;

    // Browse Search & Filter Controls
    private JTextField searchLocationField;
    private JComboBox<String> filterCategoryBox;
    private JComboBox<String> filterStatusBox;

    // Post Form Fields
    private JTextField titleField, priceField, locationField, ownerNameField, ownerPhoneField, exactAddressField;
    private JComboBox<String> categoryBox;
    private JTextArea descriptionArea;
    private JLabel selectedImageLabel;
    private String selectedImagePath = null;

    public EasyRentApp() {
        setTitle("EasyRent - Dynamic Rental & Property Access Platform");
        setSize(1060, 740);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createHeaderPanel(), BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 14));
        tabbedPane.addTab("1. Browse Rentals", createBrowsePanel());
        tabbedPane.addTab("2. Post an Asset", createPostPanel());
        tabbedPane.addTab("3. My Uploaded Assets (Manage / Delete)", createMyAssetsPanel());
        tabbedPane.addTab("4. Login / Create Account", createAuthPanel());

        add(tabbedPane, BorderLayout.CENTER);
        refreshUI();
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(24, 58, 92));
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel brandLabel = new JLabel("EasyRent");
        brandLabel.setForeground(Color.WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 24));

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightPanel.setOpaque(false);

        userStatusLabel = new JLabel("Guest Mode (Contacts Locked)");
        userStatusLabel.setForeground(new Color(220, 235, 250));
        userStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        authActionButton = new JButton("Login / Sign Up");
        authActionButton.addActionListener(e -> {
            if (DataStore.getCurrentUser() != null) {
                DataStore.logout();
                JOptionPane.showMessageDialog(this, "Logged out successfully.");
                refreshUI();
            } else {
                tabbedPane.setSelectedIndex(3);
            }
        });

        rightPanel.add(userStatusLabel);
        rightPanel.add(authActionButton);

        header.add(brandLabel, BorderLayout.WEST);
        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private JPanel createBrowsePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel topWrapper = new JPanel(new BorderLayout(8, 8));

        JLabel infoBanner = new JLabel(
            "All listings below are uploaded live by property owners. Pay 500 RWF to unlock Owner Names, Phone Numbers & Exact Addresses."
        );
        infoBanner.setFont(new Font("SansSerif", Font.ITALIC, 13));
        infoBanner.setForeground(new Color(60, 60, 60));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        filterBar.setBackground(new Color(240, 244, 248));
        filterBar.setBorder(new LineBorder(new Color(210, 220, 230), 1, true));

        searchLocationField = new JTextField(16);
        filterCategoryBox = new JComboBox<>(new String[]{
            "All Categories", "Residential House", "Apartment", "Single Room", "Commercial Shop", "Vehicle / Equipment"
        });
        filterStatusBox = new JComboBox<>(new String[]{
            "All Listings", "Only Available (Need Client)"
        });

        JButton searchBtn = new JButton("Search / Filter");
        searchBtn.setBackground(new Color(24, 58, 92));
        searchBtn.setForeground(Color.WHITE);
        searchBtn.addActionListener(e -> renderListings());

        JButton resetBtn = new JButton("Reset");
        resetBtn.addActionListener(e -> {
            searchLocationField.setText("");
            filterCategoryBox.setSelectedIndex(0);
            filterStatusBox.setSelectedIndex(0);
            renderListings();
        });

        filterBar.add(new JLabel("Location / Title:"));
        filterBar.add(searchLocationField);
        filterBar.add(new JLabel("Category:"));
        filterBar.add(filterCategoryBox);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(filterStatusBox);
        filterBar.add(searchBtn);
        filterBar.add(resetBtn);

        topWrapper.add(infoBanner, BorderLayout.NORTH);
        topWrapper.add(filterBar, BorderLayout.SOUTH);
        panel.add(topWrapper, BorderLayout.NORTH);

        listingsContainer = new JPanel();
        listingsContainer.setLayout(new BoxLayout(listingsContainer, BoxLayout.Y_AXIS));

        JScrollPane scrollPane = new JScrollPane(listingsContainer);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void renderListings() {
        listingsContainer.removeAll();
        User user = DataStore.getCurrentUser();
        boolean canViewContacts = (user != null && user.isSubscribed());

        String locQuery = (searchLocationField != null) ? searchLocationField.getText() : "";
        String catQuery = (filterCategoryBox != null) ? (String) filterCategoryBox.getSelectedItem() : "All Categories";
        String statusQuery = (filterStatusBox != null) ? (String) filterStatusBox.getSelectedItem() : "All Listings";

        List<Listing> results = DataStore.searchListings(locQuery, catQuery, statusQuery);

        if (results.isEmpty()) {
            JLabel emptyLabel = new JLabel("No assets uploaded yet (or none match your filter). Create an account to upload the first listing!");
            emptyLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            emptyLabel.setForeground(Color.GRAY);
            emptyLabel.setBorder(new EmptyBorder(30, 10, 10, 10));
            listingsContainer.add(emptyLabel);
        }

        for (Listing item : results) {
            JPanel card = new JPanel(new BorderLayout(14, 8));
            card.setBackground(item.isConcurred() ? new Color(250, 245, 245) : Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(item.isConcurred() ? new Color(210, 150, 150) : new Color(200, 210, 220), 1, true),
                new EmptyBorder(12, 14, 12, 14)
            ));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 205));

            card.add(createPhotoThumbnail(item.getImagePath()), BorderLayout.WEST);

            JPanel contentPanel = new JPanel(new BorderLayout(6, 6));
            contentPanel.setOpaque(false);

            // Top: Title + Availability Badge + Price
            JPanel topRow = new JPanel(new BorderLayout());
            topRow.setOpaque(false);

            JPanel titleAndBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            titleAndBadge.setOpaque(false);

            JLabel title = new JLabel(item.getTitle() + " [" + item.getCategory() + "]");
            title.setFont(new Font("SansSerif", Font.BOLD, 16));
            title.setForeground(new Color(24, 58, 92));

            JLabel statusBadge = new JLabel(
                item.isConcurred() ? "  CONCURRED / RENTED OUT  " : "  AVAILABLE (STILL WANTS CLIENT)  "
            );
            statusBadge.setOpaque(true);
            statusBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
            statusBadge.setForeground(Color.WHITE);
            statusBadge.setBackground(item.isConcurred() ? new Color(185, 55, 55) : new Color(34, 139, 87));

            titleAndBadge.add(title);
            titleAndBadge.add(statusBadge);

            JLabel price = new JLabel(String.format("%,.0f RWF / month", item.getMonthlyPriceRwf()));
            price.setFont(new Font("SansSerif", Font.BOLD, 15));
            price.setForeground(new Color(0, 128, 75));

            topRow.add(titleAndBadge, BorderLayout.WEST);
            topRow.add(price, BorderLayout.EAST);

            JPanel midPanel = new JPanel(new GridLayout(2, 1, 4, 4));
            midPanel.setOpaque(false);
            midPanel.add(new JLabel("General Location: " + item.getGeneralLocation()));
            midPanel.add(new JLabel("Details: " + item.getDescription()));

            JPanel bottomRow = new JPanel(new BorderLayout());
            bottomRow.setOpaque(false);
            bottomRow.setBorder(new EmptyBorder(6, 0, 0, 0));

            if (canViewContacts) {
                JLabel unlockedInfo = new JLabel(
                    "UNLOCKED -> Owner: " + item.getOwnerName() +
                    " | Phone: " + item.getOwnerPhone() +
                    " | Exact Address: " + item.getExactAddress()
                );
                unlockedInfo.setFont(new Font("SansSerif", Font.BOLD, 12));
                unlockedInfo.setForeground(new Color(0, 110, 60));
                bottomRow.add(unlockedInfo, BorderLayout.WEST);
            } else {
                JLabel lockedInfo = new JLabel("Owner Name, Phone & Exact Address: [HIDDEN - Subscription Required]");
                lockedInfo.setForeground(new Color(180, 50, 50));
                lockedInfo.setFont(new Font("SansSerif", Font.BOLD, 12));

                JButton unlockBtn = new JButton("Unlock Contacts (500 RWF)");
                unlockBtn.setBackground(new Color(230, 126, 34));
                unlockBtn.setForeground(Color.WHITE);
                unlockBtn.setFocusPainted(false);
                unlockBtn.addActionListener(e -> openSubscriptionDialog());

                bottomRow.add(lockedInfo, BorderLayout.WEST);
                bottomRow.add(unlockBtn, BorderLayout.EAST);
            }

            contentPanel.add(topRow, BorderLayout.NORTH);
            contentPanel.add(midPanel, BorderLayout.CENTER);
            contentPanel.add(bottomRow, BorderLayout.SOUTH);

            card.add(contentPanel, BorderLayout.CENTER);
            listingsContainer.add(card);
            listingsContainer.add(Box.createRigidArea(new Dimension(0, 12)));
        }

        listingsContainer.revalidate();
        listingsContainer.repaint();
    }

    private JPanel createMyAssetsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel headerNote = new JLabel(
            "Manage your uploaded assets: mark whether an asset is CONCURRED (taken by a client) or STILL AVAILABLE, or delete it anytime."
        );
        headerNote.setFont(new Font("SansSerif", Font.BOLD, 13));
        panel.add(headerNote, BorderLayout.NORTH);

        myAssetsContainer = new JPanel();
        myAssetsContainer.setLayout(new BoxLayout(myAssetsContainer, BoxLayout.Y_AXIS));

        JScrollPane scrollPane = new JScrollPane(myAssetsContainer);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private void renderMyAssets() {
        myAssetsContainer.removeAll();
        User user = DataStore.getCurrentUser();

        if (user == null) {
            JLabel loginMsg = new JLabel("Please log in to view, update status, or delete your uploaded assets.");
            loginMsg.setFont(new Font("SansSerif", Font.BOLD, 14));
            loginMsg.setForeground(Color.GRAY);
            loginMsg.setBorder(new EmptyBorder(30, 10, 10, 10));
            myAssetsContainer.add(loginMsg);
            myAssetsContainer.revalidate();
            myAssetsContainer.repaint();
            return;
        }

        List<Listing> myItems = DataStore.getMyListings();
        if (myItems.isEmpty()) {
            JLabel emptyMsg = new JLabel("You haven't uploaded any assets yet. Go to '2. Post an Asset' to upload one.");
            emptyMsg.setFont(new Font("SansSerif", Font.BOLD, 14));
            emptyMsg.setForeground(Color.GRAY);
            emptyMsg.setBorder(new EmptyBorder(30, 10, 10, 10));
            myAssetsContainer.add(emptyMsg);
        }

        for (Listing item : myItems) {
            JPanel row = new JPanel(new BorderLayout(12, 8));
            row.setBackground(Color.WHITE);
            row.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 210, 220), 1, true),
                new EmptyBorder(12, 16, 12, 16)
            ));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));

            JPanel infoCol = new JPanel(new GridLayout(2, 1, 4, 4));
            infoCol.setOpaque(false);
            JLabel titleLbl = new JLabel(item.getTitle() + " (" + item.getGeneralLocation() + ") - " + String.format("%,.0f RWF/mo", item.getMonthlyPriceRwf()));
            titleLbl.setFont(new Font("SansSerif", Font.BOLD, 15));

            String statusText = item.isConcurred()
                ? "Current Status: CONCURRED (Client secured / Rented out)"
                : "Current Status: AVAILABLE (Still looking for a client)";
            JLabel statusLbl = new JLabel(statusText);
            statusLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
            statusLbl.setForeground(item.isConcurred() ? new Color(185, 55, 55) : new Color(34, 139, 87));

            infoCol.add(titleLbl);
            infoCol.add(statusLbl);

            // Action Buttons: Toggle Status + Delete
            JPanel btnCol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
            btnCol.setOpaque(false);

            JButton toggleBtn = new JButton(
                item.isConcurred() ? "Reopen (Still Wants Client)" : "Mark as Concurred (Taken)"
            );
            toggleBtn.setBackground(item.isConcurred() ? new Color(34, 139, 87) : new Color(230, 126, 34));
            toggleBtn.setForeground(Color.WHITE);
            toggleBtn.addActionListener(e -> {
                String nextStatus = item.isConcurred() ? "AVAILABLE" : "CONCURRED";
                if (DataStore.toggleListingStatus(item.getId(), nextStatus)) {
                    refreshUI();
                }
            });

            JButton deleteBtn = new JButton("Delete Asset");
            deleteBtn.setBackground(new Color(192, 57, 43));
            deleteBtn.setForeground(Color.WHITE);
            deleteBtn.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to permanently delete '" + item.getTitle() + "'?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION
                );
                if (confirm == JOptionPane.YES_OPTION && DataStore.deleteListing(item.getId())) {
                    JOptionPane.showMessageDialog(this, "Asset deleted successfully.");
                    refreshUI();
                }
            });

            btnCol.add(toggleBtn);
            btnCol.add(deleteBtn);

            row.add(infoCol, BorderLayout.CENTER);
            row.add(btnCol, BorderLayout.EAST);

            myAssetsContainer.add(row);
            myAssetsContainer.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        myAssetsContainer.revalidate();
        myAssetsContainer.repaint();
    }

    private void openSubscriptionDialog() {
        User user = DataStore.getCurrentUser();
        if (user == null) {
            JOptionPane.showMessageDialog(this,
                "Please log in or create an account first before paying the 500 RWF subscription.",
                "Account Required", JOptionPane.WARNING_MESSAGE);
            tabbedPane.setSelectedIndex(3);
            return;
        }

        // Step 1: Enter Phone Number & Channel to receive Payment Prompt
        JPanel step1Panel = new JPanel(new GridLayout(0, 1, 6, 6));
        step1Panel.add(new JLabel("<html><b>Subscription Fee:</b> 500 RWF (Unlocks all owner contacts)</html>"));
        step1Panel.add(new JLabel("<html><b>Destination Account:</b> " + PaymentGatewayService.BANK_NAME + " - <font color='blue'>" + PaymentGatewayService.NCBA_ACCOUNT + "</font></html>"));
        step1Panel.add(new JSeparator());

        step1Panel.add(new JLabel("Select Payment Channel:"));
        String[] channels = {"MTN Mobile Money (MoMo Pay)", "Airtel Money", "Bank Transfer (NCBA / Other Bank)"};
        JComboBox<String> channelBox = new JComboBox<>(channels);
        step1Panel.add(channelBox);

        step1Panel.add(new JLabel("Enter Phone Number to Receive Payment Prompt:"));
        JTextField phoneField = new JTextField(user.getPhone());
        step1Panel.add(phoneField);

        int sendPrompt = JOptionPane.showConfirmDialog(
            this, step1Panel, "Step 1: Send 500 RWF Payment Prompt", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (sendPrompt != JOptionPane.OK_OPTION) return;

        String payerPhone = phoneField.getText().trim();
        String channel = (String) channelBox.getSelectedItem();
        String generatedRef = PaymentGatewayService.dispatchPaymentPromptToPhone(payerPhone, channel);

        if (generatedRef == null) {
            JOptionPane.showMessageDialog(this, "Please enter a valid 10-digit phone number (e.g., 0788123456).", "Invalid Phone", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Step 2: Simulated SMS / USSD Prompt Confirmation on the Provided Phone Number
        JPanel step2Panel = new JPanel(new GridLayout(0, 1, 6, 6));
        step2Panel.add(new JLabel("<html><font color='green'><b>PAYMENT PROMPT SENT TO: " + payerPhone + "</b></font></html>"));
        step2Panel.add(new JLabel("<html><i>SMS / USSD Notification:</i> \"Approve payment of <b>500 RWF</b> via " + channel + "</html>"));
        step2Panel.add(new JLabel("<html>to <b>" + PaymentGatewayService.BANK_NAME + " (" + PaymentGatewayService.NCBA_ACCOUNT + ")</b>.\"</html>"));
        step2Panel.add(new JSeparator());
        step2Panel.add(new JLabel("Payment Reference Code (Confirm below once approved on phone):"));
        JTextField confirmRefField = new JTextField(generatedRef);
        step2Panel.add(confirmRefField);

        int confirmPay = JOptionPane.showConfirmDialog(
            this, step2Panel, "Step 2: Confirm Payment Settlement", JOptionPane.OK_CANCEL_OPTION, JOptionPane.INFORMATION_MESSAGE
        );

        if (confirmPay == JOptionPane.OK_OPTION) {
            if (DataStore.processSubscription(payerPhone, channel, confirmRefField.getText())) {
                JOptionPane.showMessageDialog(this,
                    "500 RWF Settled to NCBA Bank (" + PaymentGatewayService.NCBA_ACCOUNT + ")!\nAll owner names, phone numbers, and exact addresses are now unlocked.",
                    "Access Unlocked", JOptionPane.INFORMATION_MESSAGE);
                refreshUI();
            } else {
                JOptionPane.showMessageDialog(this, "Payment verification failed. Invalid reference.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private JLabel createPhotoThumbnail(String imagePath) {
        JLabel label = new JLabel();
        label.setPreferredSize(new Dimension(170, 140));
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        label.setBorder(new LineBorder(new Color(210, 215, 220), 1));
        label.setOpaque(true);
        label.setBackground(new Color(245, 247, 250));

        if (imagePath != null && !imagePath.trim().isEmpty()) {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) {
                ImageIcon rawIcon = new ImageIcon(imagePath);
                Image scaled = rawIcon.getImage().getScaledInstance(170, 140, Image.SCALE_SMOOTH);
                label.setIcon(new ImageIcon(scaled));
                return label;
            }
        }
        label.setText("<html><center>No Photo<br>Uploaded</center></html>");
        label.setForeground(Color.GRAY);
        return label;
    }

    private JPanel createPostPanel() {
        JPanel wrapper = new JPanel(new BorderLayout(10, 10));
        wrapper.setBorder(new EmptyBorder(15, 40, 15, 40));

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 8));

        titleField = new JTextField();
        categoryBox = new JComboBox<>(new String[]{"Residential House", "Apartment", "Single Room", "Commercial Shop", "Vehicle / Equipment"});
        priceField = new JTextField();
        locationField = new JTextField();
        descriptionArea = new JTextArea(2, 20);
        ownerNameField = new JTextField();
        ownerPhoneField = new JTextField();
        exactAddressField = new JTextField();

        JPanel photoPickerPanel = new JPanel(new BorderLayout(8, 0));
        JButton choosePhotoBtn = new JButton("Choose Photo...");
        selectedImageLabel = new JLabel("No file selected");
        selectedImageLabel.setForeground(Color.GRAY);
        choosePhotoBtn.addActionListener(e -> handleChoosePhoto());
        photoPickerPanel.add(choosePhotoBtn, BorderLayout.WEST);
        photoPickerPanel.add(selectedImageLabel, BorderLayout.CENTER);

        form.add(new JLabel("Asset / House Title:")); form.add(titleField);
        form.add(new JLabel("Category:")); form.add(categoryBox);
        form.add(new JLabel("Monthly Rent (RWF):")); form.add(priceField);
        form.add(new JLabel("General Location (Public):")); form.add(locationField);
        form.add(new JLabel("Description (Public):")); form.add(new JScrollPane(descriptionArea));
        form.add(new JLabel("Asset Photo (Optional):")); form.add(photoPickerPanel);
        form.add(new JLabel("Owner Full Name (Locked until 500 RWF paid):")); form.add(ownerNameField);
        form.add(new JLabel("Owner Phone Number (Locked until 500 RWF paid):")); form.add(ownerPhoneField);
        form.add(new JLabel("Exact Street/House Address (Locked until 500 RWF paid):")); form.add(exactAddressField);

        JButton submitBtn = new JButton("Publish Asset to EasyRent");
        submitBtn.setBackground(new Color(24, 58, 92));
        submitBtn.setForeground(Color.WHITE);
        submitBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        submitBtn.addActionListener(e -> handlePostSubmission());

        wrapper.add(new JLabel("<html><h3>Upload Asset for Rent (Account Required)</h3></html>"), BorderLayout.NORTH);
        wrapper.add(form, BorderLayout.CENTER);
        wrapper.add(submitBtn, BorderLayout.SOUTH);
        return wrapper;
    }

    private void handleChoosePhoto() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Asset Photo");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Image Files (JPG, PNG, GIF)", "jpg", "jpeg", "png", "gif"));

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File chosenFile = fileChooser.getSelectedFile();
            try {
                File imagesDir = new File("images");
                if (!imagesDir.exists()) imagesDir.mkdirs();
                String uniqueName = System.currentTimeMillis() + "_" + chosenFile.getName();
                Path destination = Paths.get("images", uniqueName);
                Files.copy(chosenFile.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);

                selectedImagePath = destination.toString();
                selectedImageLabel.setText(chosenFile.getName());
                selectedImageLabel.setForeground(new Color(0, 128, 75));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Could not copy image: " + ex.getMessage(), "Image Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handlePostSubmission() {
        if (DataStore.getCurrentUser() == null) {
            JOptionPane.showMessageDialog(this,
                "You must create an account or log in before uploading an asset!",
                "Account Required", JOptionPane.WARNING_MESSAGE);
            tabbedPane.setSelectedIndex(3);
            return;
        }

        try {
            String title = titleField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            String genLoc = locationField.getText().trim();
            String desc = descriptionArea.getText().trim();
            String oName = ownerNameField.getText().trim();
            String oPhone = ownerPhoneField.getText().trim();
            String exactAddr = exactAddressField.getText().trim();

            if (title.isEmpty() || genLoc.isEmpty() || oName.isEmpty() || oPhone.isEmpty() || exactAddr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill in all required fields.");
                return;
            }

            DataStore.addListing(title, (String) categoryBox.getSelectedItem(), price, genLoc, desc, selectedImagePath, oName, oPhone, exactAddr);
            JOptionPane.showMessageDialog(this, "Asset published! You can manage its status or delete it anytime under '3. My Uploaded Assets'.");

            titleField.setText(""); priceField.setText(""); locationField.setText("");
            descriptionArea.setText(""); exactAddressField.setText("");
            selectedImagePath = null;
            selectedImageLabel.setText("No file selected");
            selectedImageLabel.setForeground(Color.GRAY);

            refreshUI();
            tabbedPane.setSelectedIndex(0);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number for Monthly Rent (RWF).");
        }
    }

    private JPanel createAuthPanel() {
        JPanel container = new JPanel(new GridLayout(1, 2, 25, 0));
        container.setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel loginBox = new JPanel(new GridLayout(0, 1, 8, 8));
        loginBox.setBorder(BorderFactory.createTitledBorder("Existing User Login"));
        JTextField loginEmail = new JTextField();
        JPasswordField loginPass = new JPasswordField();
        JButton loginBtn = new JButton("Login");
        loginBtn.addActionListener(e -> {
            User u = DataStore.login(loginEmail.getText(), new String(loginPass.getPassword()));
            if (u != null) {
                JOptionPane.showMessageDialog(this, "Welcome back, " + u.getFullName() + "!");
                refreshUI();
                tabbedPane.setSelectedIndex(0);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid email or password.", "Login Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        loginBox.add(new JLabel("Email:")); loginBox.add(loginEmail);
        loginBox.add(new JLabel("Password:")); loginBox.add(loginPass);
        loginBox.add(loginBtn);

        JPanel regBox = new JPanel(new GridLayout(0, 1, 8, 8));
        regBox.setBorder(BorderFactory.createTitledBorder("Create New Account (Owners & Renters)"));
        JTextField regName = new JTextField();
        JTextField regEmail = new JTextField();
        JTextField regPhone = new JTextField();
        JPasswordField regPass = new JPasswordField();
        JButton regBtn = new JButton("Create Account");
        regBtn.addActionListener(e -> {
            if (regName.getText().trim().isEmpty() || regEmail.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Name and Email are required.");
                return;
            }
            User u = DataStore.register(regName.getText(), regEmail.getText(), regPhone.getText(), new String(regPass.getPassword()));
            if (u != null) {
                JOptionPane.showMessageDialog(this, "Account created! You are now logged in as " + u.getFullName());
                refreshUI();
                tabbedPane.setSelectedIndex(0);
            } else {
                JOptionPane.showMessageDialog(this, "Email already registered.");
            }
        });
        regBox.add(new JLabel("Full Name:")); regBox.add(regName);
        regBox.add(new JLabel("Email Address:")); regBox.add(regEmail);
        regBox.add(new JLabel("Phone Number (used for Mobile Money prompts):")); regBox.add(regPhone);
        regBox.add(new JLabel("Password:")); regBox.add(regPass);
        regBox.add(regBtn);

        container.add(loginBox);
        container.add(regBox);
        return container;
    }

    private void refreshUI() {
        User u = DataStore.getCurrentUser();
        if (u == null) {
            userStatusLabel.setText("Guest Mode (Contacts Locked)");
            authActionButton.setText("Login / Sign Up");
        } else {
            String subStatus = u.isSubscribed() ? "SUBSCRIBED (Contacts Unlocked)" : "FREE ACCOUNT (Contacts Locked)";
            userStatusLabel.setText(u.getFullName() + " | " + subStatus);
            authActionButton.setText("Logout");
            if (ownerNameField != null) {
                ownerNameField.setText(u.getFullName());
                ownerPhoneField.setText(u.getPhone());
            }
        }
        renderListings();
        renderMyAssets();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EasyRentApp().setVisible(true));
    }
}