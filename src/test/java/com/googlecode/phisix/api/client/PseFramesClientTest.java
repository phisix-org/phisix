/**
 * Copyright 2012 the original author or authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.googlecode.phisix.api.client;

import static org.junit.Assert.*;

import java.util.Calendar;
import java.util.TimeZone;

import jakarta.xml.bind.DateAdapter;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.Before;
import org.junit.Test;

import com.googlecode.phisix.api.model.Stock;
import com.googlecode.phisix.api.model.Stocks;

public class PseFramesClientTest {

	private PseFramesClient pseClient;

	@Before
	public void setUp() {
		pseClient = new PseFramesClient();
	}
	
	@Test
	public void getSecuritiesAndIndicesForPublic() {
		Stocks actual = pseClient.getSecuritiesAndIndicesForPublic();
		assertNotNull(actual);
		assertNotNull("PSE page no longer shows a readable trading date", actual.getAsOf());
		for (Stock stock : actual.getStocks()) {
			System.out.println(stock);
		}
	}

	@Test
	public void parseUsesTradingDateAndTimeFromPage() {
		Stocks actual = parse("As of December 23, 2025 | 03:00:00 PM");

		assertEquals(1, actual.getStocks().size());
		assertEquals("BDO", actual.getStocks().get(0).getSymbol());
		Calendar expected = Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila"));
		expected.clear();
		expected.set(2025, Calendar.DECEMBER, 23, 15, 0, 0);
		assertEquals(expected.getTimeInMillis(), actual.getAsOf().getTimeInMillis());
	}

	@Test
	public void parseReadsTimesAndFallsBackToMidnight() {
		assertEquals("2026-12-29T11:50:49+08:00", asOf("As of December 29, 2026 | 11:50:49 AM"));
		assertEquals("2026-12-29T12:05:00+08:00", asOf("As of December 29, 2026 | 12:05:00 PM"));
		assertEquals("2026-12-29T09:30:00+08:00", asOf("As of December 29, 2026 | 9:30:00 AM"));
		assertEquals("2026-12-29T00:00:00+08:00", asOf("As of December 29, 2026"));
		assertEquals("2026-12-29T00:00:00+08:00", asOf("As of December 29, 2026 | 13:75:00 PM"));
	}

	private String asOf(String text) {
		return DateAdapter.printDateTime(parse(text).getAsOf());
	}

	@Test
	public void parseHandlesExtraSpacesAndSingleDigitDay() {
		Calendar actual = parse(" As of  January 5, 2026 (updated-end-of-day)").getAsOf();

		assertEquals(2026, actual.get(Calendar.YEAR));
		assertEquals(Calendar.JANUARY, actual.get(Calendar.MONTH));
		assertEquals(5, actual.get(Calendar.DAY_OF_MONTH));
	}

	@Test
	public void parseLeavesDateEmptyWhenMissingOrInvalid() {
		assertNull(parse("").getAsOf());
		assertNull(parse("As of Foo 23, 2025").getAsOf());
	}

	@Test
	public void closingPricesNeedAClosedMarketAndADate() {
		Stocks actual = pseClient.parseClosingPrices(page("Market Closed", "As of December 29, 2026 | 03:00:00 PM"));
		assertEquals("BDO", actual.getStocks().get(0).getSymbol());
		assertNotNull(actual.getAsOf());

		assertNull(pseClient.parseClosingPrices(page("Market Open", "As of December 29, 2026 | 11:50:49 AM")));
		assertNull(pseClient.parseClosingPrices(page("", "As of December 29, 2026 | 03:00:00 PM")));
		assertNull(pseClient.parseClosingPrices(page("Market Closed", "")));
	}

	private Stocks parse(String asOf) {
		return pseClient.parse(page("Market Closed", asOf));
	}

	private static Document page(String status, String asOf) {
		String json = "[{'StockName':'BDO Unibank, Inc.','StockSymbol':'BDO','Volume':10,'Price':'121.50','PercentChange':'0.05'}]"
				.replace("'", "&quot;");
		return Jsoup.parse("<input id=\"JsonId\" value=\"" + json + "\">"
				+ "<div id=\"market-status\">" + status + "</div>"
				+ "<div class=\"date-col\">" + asOf + "</div>");
	}
}
