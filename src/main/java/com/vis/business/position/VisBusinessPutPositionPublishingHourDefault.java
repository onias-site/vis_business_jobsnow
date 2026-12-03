package com.vis.business.position;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityPosition;

/**
 * The default value of the {@code publishingHour} of the position (since 2026-12-02): the hour at which the positions were
 * always published in the groups of instant messages, {@value #DEFAULT_PUBLISHING_HOUR}, stored as an integer (a
 * {@code defaultStrings} would store a text). Run by {@code CcpJsonFieldDefaultValuesEngine} only when the field is
 * absent. The positions saved before the field existed are read with the same hour ({@link #getPublishingHour}).
 */
public class VisBusinessPutPositionPublishingHourDefault implements CcpBusiness {

	/** The hour of the day of the publishing in the groups when the position does not choose one. */
	public static final int DEFAULT_PUBLISHING_HOUR = 10;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessPutPositionPublishingHourDefault INSTANCE = new VisBusinessPutPositionPublishingHourDefault();

	private VisBusinessPutPositionPublishingHourDefault() {}

	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation withDefault = json.put(VisEntityPosition.Fields.publishingHour, DEFAULT_PUBLISHING_HOUR);
		return withDefault;
	}

	/**
	 * The hour of the day at which the position is published in the groups.
	 * @param position the position, as stored
	 * @return its {@code publishingHour}, or {@value #DEFAULT_PUBLISHING_HOUR} for a position saved before the field
	 */
	public static int getPublishingHour(CcpJsonRepresentation position) {
		boolean absent = false == position.containsAllFields(VisEntityPosition.Fields.publishingHour);
		if(absent) {
			return DEFAULT_PUBLISHING_HOUR;
		}
		Integer publishingHour = position.getAsIntegerNumber(VisEntityPosition.Fields.publishingHour);
		return publishingHour;
	}
}
