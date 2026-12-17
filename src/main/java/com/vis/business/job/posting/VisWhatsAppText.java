package com.vis.business.job.posting;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * The html of Telegram as the plain text of a WhatsApp message (since 2026-12-17): a link becomes
 * {@code text (address)}, the bold goes away and the escaped characters come back.
 */
public class VisWhatsAppText {

	/** The texts of this class. */
	enum Constants implements CcpJsonFieldName {
		/** A link, with its address and its text. */
		LINK { public String getValue() { return "<a href=\"([^\"]*)\">(.*?)</a>"; } },
		/** What a link becomes: its text and its address. */
		LINK_TEMPLATE { public String getValue() { return "$2 ($1)"; } },
		BOLD_TAG { public String getValue() { return "</?b>"; } },
		EMPTY { public String getValue() { return ""; } },
		LESS_THAN { public String getValue() { return "<"; } },
		LESS_THAN_ESCAPED { public String getValue() { return "&lt;"; } },
		GREATER_THAN { public String getValue() { return ">"; } },
		GREATER_THAN_ESCAPED { public String getValue() { return "&gt;"; } },
		AMPERSAND { public String getValue() { return "&"; } },
		AMPERSAND_ESCAPED { public String getValue() { return "&amp;"; } },
	}

	/** A link of the html. */
	private static final Pattern LINK = Pattern.compile(Constants.LINK.getValue(), Pattern.DOTALL);

	/** The plain text. */
	public final String content;

	/**
	 * Turns the html of Telegram into plain text.
	 * @param telegramHtml the html, as the groups of Telegram receive it
	 */
	public VisWhatsAppText(String telegramHtml) {
		Matcher links = LINK.matcher(telegramHtml);
		String linkTemplate = Constants.LINK_TEMPLATE.getValue();
		String withoutLinks = links.replaceAll(linkTemplate);
		String boldTag = Constants.BOLD_TAG.getValue();
		String empty = Constants.EMPTY.getValue();
		String withoutTags = withoutLinks.replaceAll(boldTag, empty);
		String withLessThan = withoutTags.replace(Constants.LESS_THAN_ESCAPED.getValue(), Constants.LESS_THAN.getValue());
		String withGreaterThan = withLessThan.replace(Constants.GREATER_THAN_ESCAPED.getValue(), Constants.GREATER_THAN.getValue());
		// the ampersand comes back last: an escape typed in the text itself is not undone twice
		this.content = withGreaterThan.replace(Constants.AMPERSAND_ESCAPED.getValue(), Constants.AMPERSAND.getValue());
	}

	public String toString() {
		return this.content;
	}
}
