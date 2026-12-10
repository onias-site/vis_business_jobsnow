package com.vis.services;

import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.business.grouper.JnBusinessGetGrouperCharts;
import com.jn.json.fields.validation.JnGrouperChartsScreens;
import com.jn.services.JnService;
import com.vis.business.resume.VisBusinessResumeRankings;
import com.vis.business.statistics.VisBusinessResumeStatisticsOfTheRegion;
import com.vis.business.statistics.VisBusinessResumeTotals;

/**
 * The statistics of the active resumes (supply against demand), read by id from the groups of ddd (OQL). They are public.
 */
public enum VisServiceResumeStatistics implements JnService {
	/** The statistics of the resumes of a region. */
	GetResumeStatisticsOfTheRegion{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessResumeStatisticsOfTheRegion.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessResumeStatisticsOfTheRegion.Fields.class;
		}
	},
	/** The counters by ddd, by day and by month of insertion: the titles of the folders and the line chart. */
	GetResumeTotals{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessResumeTotals.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessResumeTotals.Fields.class;
		}
	},
	/**
	 * The rankings of the screen "My resume > Rankings": the totals of views and of job postings of each active resume,
	 * read by id from their single groups in jn_grouper.
	 */
	GetResumeRankings{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessResumeRankings.INSTANCE.execute(json);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessResumeRankings.Fields.class;
		}
	},
	/**
	 * The charts of the screen Curiosities: the counters of jn_grouper of every cost center that provides charts to it
	 * (JnEntityGrouperChartsProviders), read by id in a single round trip.
	 */
	GetCuriosities{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String screen = JnGrouperChartsScreens.curiosities.name();
			CcpJsonRepresentation jsonWithTheScreen = json.put(JnBusinessGetGrouperCharts.Fields.screen, screen);
			CcpJsonRepresentation response = JnBusinessGetGrouperCharts.INSTANCE.execute(jsonWithTheScreen);
			return response;
		}

		public Class<?> getJsonValidationClass() {
			return VisBusinessResumeTotals.Fields.class;
		}
	},
	;
}
