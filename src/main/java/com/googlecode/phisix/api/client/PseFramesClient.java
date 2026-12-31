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

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.googlecode.phisix.api.model.Stocks;
import com.googlecode.phisix.api.parser.GsonAwareParser;
import com.googlecode.phisix.api.parser.Parser;

/**
 * @author Edge Dalmacio
 */
public class PseFramesClient implements PseClient {

	private final static Logger LOGGER = LoggerFactory.getLogger(PseFramesClient.class);
	private static final ZoneId ASIA_MANILA = ZoneId.of("Asia/Manila");
	private static final Pattern AS_OF_PATTERN = Pattern.compile("As of (\\p{Alpha}+ \\d{1,2}, \\d{4})(?:\\s*\\|\\s*((?:0?[1-9]|1[0-2]):[0-5]\\d:[0-5]\\d [AP]M))?");
	private static final DateTimeFormatter AS_OF_DATE_FORMAT = DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.ENGLISH);
	private static final DateTimeFormatter AS_OF_TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.ENGLISH);
	private final Parser<Reader,Stocks> parser;
	
	public PseFramesClient() {
		this.parser = new GsonAwareParser();
	}

	@Override
	public Stocks getSecuritiesAndIndicesForPublic() {
		Document doc = fetch();
		return doc == null ? null : parse(doc);
	}

	@Override
	public Stocks getClosingPrices() {
		Document doc = fetch();
		return doc == null ? null : parseClosingPrices(doc);
	}

	private Document fetch() {
		try {
			return Jsoup.connect("https://frames.pse.com.ph").get();
		} catch (IOException e) {
			LOGGER.error(e.getMessage(), e);
			return null;
		}
	}

	/**
	 * The page can be stuck on a copy from earlier in the day, which still says
	 * the market is open.
	 */
	Stocks parseClosingPrices(Document doc) {
		String status = doc.select("#market-status").text();
		if (!"Market Closed".equalsIgnoreCase(status)) {
			LOGGER.warn("Not closing prices: {}, {}", status, doc.select("#market-status + .date-col").text());
			return null;
		}
		Stocks stocks = parse(doc);
		return stocks == null || stocks.getAsOf() == null ? null : stocks;
	}

	Stocks parse(Document doc) {
		Elements newsHeadlines = doc.select("#JsonId");
		if (newsHeadlines.isEmpty()) {
			return null;
		}
		Stocks stocks = parser.parse(new StringReader(newsHeadlines.get(0).attr("value")));
		stocks.setAsOf(parseAsOf(doc));
		return stocks;
	}

	/**
	 * Reads the trading date and time shown next to the market status. On weekends
	 * and holidays this is the last trading day, not today.
	 * 
	 * @return the date and time in Manila, at midnight if the page shows no time,
	 *         or null if it can't be read
	 */
	private Calendar parseAsOf(Document doc) {
		String text = doc.select("#market-status + .date-col").text();
		Matcher matcher = AS_OF_PATTERN.matcher(text);
		if (matcher.find()) {
			try {
				LocalDate date = LocalDate.parse(matcher.group(1), AS_OF_DATE_FORMAT);
				LocalTime time = matcher.group(2) == null ? LocalTime.MIDNIGHT
						: LocalTime.parse(matcher.group(2), AS_OF_TIME_FORMAT);
				return GregorianCalendar.from(date.atTime(time).atZone(ASIA_MANILA));
			} catch (DateTimeParseException e) {
				LOGGER.error("Invalid trading date: {}", text, e);
				return null;
			}
		}
		LOGGER.error("Trading date not found: {}", text);
		return null;
	}

	@Override
	public String findSecurityOrCompany(String method, boolean ajax, String body) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public String companyInfo(String method, boolean ajax, String body) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public String companyInfoHistoricalData(String method, boolean ajax, String body) {
		// TODO Auto-generated method stub
		return null;
	}

}
