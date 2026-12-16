package com.vis.business.telegram;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpStringDecorator;

/**
 * The contact of a position of Telegram, the best one its text has: an e-mail; or a link out of Telegram, the channels of
 * the JobsNow and the social networks; or a link of WhatsApp; or a number told as WhatsApp; or a Brazilian cell phone; or
 * a phone number.
 */
public final class VisTelegramContact {

	/** The texts of the rules. */
	enum Constants implements CcpJsonFieldName {
		/** A link. */
		LINK { public String getValue() { return "(?i)\\b(?:https?://|www\\.)[^\\s<>\"']{1,1900}"; } },
		/** The links that are not the contact of a position. */
		IGNORED_LINK { public String getValue() { return "(?i)t\\.me/|telegram|ccpjobsnow|youtube|youtu\\.be|instagram|facebook|twitter"; } },
		/** The links of WhatsApp. */
		WHATSAPP_LINK { public String getValue() { return "(?i)wa\\.me/|api\\.whatsapp|chat\\.whatsapp"; } },
		/** A number right after the mention to WhatsApp. */
		NUMBER_AFTER_WHATSAPP { public String getValue() { return "(?i)whats[^\\d]{0,20}(\\+?\\d[\\d\\s().-]{8,17}\\d)"; } },
		/** A number right before the mention to WhatsApp. */
		NUMBER_BEFORE_WHATSAPP { public String getValue() { return "(?i)(\\+?\\d[\\d\\s().-]{8,17}\\d)[^\\d]{0,20}whats"; } },
		/**
		 * A Brazilian cell phone, with its DDD and the 9 before its 8 digits, whatever the country code (+55) before it: the
		 * number where the resumes go by WhatsApp even when the text does not say so (since 2026-12-07).
		 */
		CELL_PHONE { public String getValue() { return "(?:\\+?55[\\s.-]?)?\\(?\\b\\d{2}\\)?[\\s.-]?9\\d{4}[\\s.-]?\\d{4}\\b"; } },
		/** A phone number with its DDD. */
		PHONE { public String getValue() { return "\\(?\\b\\d{2}\\)?[\\s.-]?9?\\d{4}[\\s.-]?\\d{4}\\b"; } },
		/** What takes the place of a link. */
		SPACE { public String getValue() { return " "; } },
		/** What is not a digit. */
		NOT_A_DIGIT { public String getValue() { return "\\D"; } },
		/** What ends a link by accident, as the punctuation of the phrase. */
		END_OF_THE_PHRASE { public String getValue() { return "[.,;:!?)\\]}]+$"; } },
	}

	/** Finds the links. */
	private static final Pattern LINK = Pattern.compile(Constants.LINK.getValue());

	/** Finds the links that do not count. */
	private static final Pattern IGNORED_LINK = Pattern.compile(Constants.IGNORED_LINK.getValue());

	/** Finds the links of WhatsApp. */
	private static final Pattern WHATSAPP_LINK = Pattern.compile(Constants.WHATSAPP_LINK.getValue());

	/** Finds the number after the mention to WhatsApp. */
	private static final Pattern NUMBER_AFTER_WHATSAPP = Pattern.compile(Constants.NUMBER_AFTER_WHATSAPP.getValue());

	/** Finds the number before the mention to WhatsApp. */
	private static final Pattern NUMBER_BEFORE_WHATSAPP = Pattern.compile(Constants.NUMBER_BEFORE_WHATSAPP.getValue());

	/** Finds the Brazilian cell phones. */
	private static final Pattern CELL_PHONE = Pattern.compile(Constants.CELL_PHONE.getValue());

	/** Finds the phone numbers. */
	private static final Pattern PHONE = Pattern.compile(Constants.PHONE.getValue());

	/** Utility class; not instantiable. */
	private VisTelegramContact() {}

	/**
	 * The contact of the position.
	 * @param text the text of the position
	 * @return the contact, empty when the text has none
	 */
	public static String find(String text) {
		String emailLinkOrWhatsApp = findEmailLinkOrWhatsApp(text);
		boolean found = false == emailLinkOrWhatsApp.isEmpty();

		if(found) {
			return emailLinkOrWhatsApp;
		}

		String phone = findPhone(text);
		return phone;
	}

	/**
	 * The first link of the text to a site where one applies, whatever else the text has (an e-mail or a WhatsApp before
	 * it does not hide it): out of Telegram, the channels of the JobsNow, the social networks and WhatsApp.
	 * @param text the text of the position
	 * @return the link, empty when the text has none
	 */
	public static String findSiteLink(String text) {
		Matcher links = LINK.matcher(text);
		while (links.find()) {
			String foundLink = links.group();
			String link = foundLink.replaceAll(Constants.END_OF_THE_PHRASE.getValue(), "");
			Matcher ignored = IGNORED_LINK.matcher(link);
			Matcher whatsApp = WHATSAPP_LINK.matcher(link);
			boolean notASite = ignored.find() || whatsApp.find();

			if(notASite) {
				continue;
			}

			return link;
		}
		return "";
	}

	/**
	 * The first link of WhatsApp of the text.
	 * @param text the text of the position
	 * @return the link, empty when the text has none
	 */
	private static String findWhatsAppLink(String text) {
		Matcher links = LINK.matcher(text);
		while (links.find()) {
			String foundLink = links.group();
			String link = foundLink.replaceAll(Constants.END_OF_THE_PHRASE.getValue(), "");
			Matcher ignored = IGNORED_LINK.matcher(link);
			boolean ignoredLink = ignored.find();

			if(ignoredLink) {
				continue;
			}

			Matcher whatsApp = WHATSAPP_LINK.matcher(link);
			boolean notFromWhatsApp = false == whatsApp.find();

			if(notFromWhatsApp) {
				continue;
			}

			return link;
		}
		return "";
	}

	/**
	 * The contact of the position that is not a landline (since 2026-12-03, the contact that {@code /salvarVaga} requires):
	 * an e-mail; or a link out of Telegram, the channels of the JobsNow and the social networks (the site where one
	 * applies); or a link of WhatsApp; or a number told as WhatsApp; or, since 2026-12-07, a Brazilian cell phone, which
	 * takes the resumes by WhatsApp even when the text does not say so ("enviar currículo para o 11982756522").
	 * @param text the text of the position
	 * @return the contact, empty when the text has none of them
	 */
	public static String findEmailLinkOrWhatsApp(String text) {
		CcpStringDecorator textDecorator = new CcpStringDecorator(text);
		CcpEmailDecorator emailsOfTheText = textDecorator.email();
		Set<String> emails = emailsOfTheText.findAllInText();
		boolean hasAnEmail = false == emails.isEmpty();

		if(hasAnEmail) {
			return emails.iterator().next();
		}

		String siteLink = findSiteLink(text);
		boolean hasASiteLink = false == siteLink.isEmpty();

		if(hasASiteLink) {
			return siteLink;
		}

		String whatsAppLink = findWhatsAppLink(text);
		boolean hasAWhatsAppLink = false == whatsAppLink.isEmpty();

		if(hasAWhatsAppLink) {
			return whatsAppLink;
		}

		String number = findWhatsAppNumber(text);
		boolean hasANumberToldAsWhatsApp = false == number.isEmpty();

		if(hasANumberToldAsWhatsApp) {
			return number;
		}

		String cellPhone = findCellPhone(text);
		return cellPhone;
	}

	/**
	 * A Brazilian cell phone, only its digits.
	 * @param text the text of the position
	 * @return the digits, empty when the text has no Brazilian cell phone
	 */
	private static String findCellPhone(String text) {
		Matcher cellPhone = CELL_PHONE.matcher(text);

		if(cellPhone.find()) {
			return cellPhone.group().replaceAll(Constants.NOT_A_DIGIT.getValue(), "");
		}

		return "";
	}

	/**
	 * The text with no links, whose addresses say nothing about the skills of the position.
	 * @param text the text of the position
	 * @return the text without its links
	 */
	public static String removeLinks(String text) {
		Matcher links = LINK.matcher(text);
		String withoutLinks = links.replaceAll(Constants.SPACE.getValue());
		return withoutLinks;
	}

	/**
	 * The number told as WhatsApp, only its digits so that its formats are the same contact.
	 * @param text the text of the position
	 * @return the digits, empty when the text has no number told as WhatsApp
	 */
	private static String findWhatsAppNumber(String text) {
		Matcher numberAfter = NUMBER_AFTER_WHATSAPP.matcher(text);

		if(numberAfter.find()) {
			return numberAfter.group(1).replaceAll(Constants.NOT_A_DIGIT.getValue(), "");
		}

		Matcher numberBefore = NUMBER_BEFORE_WHATSAPP.matcher(text);

		if(numberBefore.find()) {
			return numberBefore.group(1).replaceAll(Constants.NOT_A_DIGIT.getValue(), "");
		}

		return "";
	}

	/**
	 * A phone number, only its digits.
	 * @param text the text of the position
	 * @return the digits, empty when the text has no phone number
	 */
	private static String findPhone(String text) {
		Matcher phone = PHONE.matcher(text);

		if(phone.find()) {
			return phone.group().replaceAll(Constants.NOT_A_DIGIT.getValue(), "");
		}

		return "";
	}
}
