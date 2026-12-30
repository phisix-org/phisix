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

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import jakarta.ws.rs.client.Client;

import org.jboss.resteasy.client.jaxrs.ResteasyClientBuilder;
import org.jboss.resteasy.client.jaxrs.ResteasyWebTarget;
import org.jboss.resteasy.client.jaxrs.engines.URLConnectionEngine;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.googlecode.phisix.api.ext.StocksProvider;
import com.googlecode.phisix.api.model.Stock;
import com.googlecode.phisix.api.model.Stocks;
import com.sun.net.httpserver.HttpServer;

public class PhisixClientTest {

	private HttpServer server;

	@Before
	public void setUp() throws IOException {
		byte[] body = ("{\"stocks\":[{\"name\":\"SM Investments\",\"price\":{\"currency\":\"PHP\",\"amount\":846.50},"
				+ "\"volume\":211060,\"symbol\":\"SM\"}],\"as_of\":\"2024-07-10T00:00:00+08:00\"}").getBytes(StandardCharsets.UTF_8);
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", exchange -> {
			boolean found = "/stocks/SM.2024-07-10.json".equals(exchange.getRequestURI().getPath());
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(found ? 200 : 404, found ? body.length : -1);
			if (found) {
				exchange.getResponseBody().write(body);
			}
			exchange.close();
		});
		server.start();
	}

	@After
	public void tearDown() {
		server.stop(0);
	}

	@Test
	public void getStockByDate() {
		Client client = ((ResteasyClientBuilder) ResteasyClientBuilder.newBuilder())
				.httpEngine(new URLConnectionEngine())
				.register(StocksProvider.class)
				.build();
		ResteasyWebTarget target = (ResteasyWebTarget) client.target(
				"http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort());
		PhisixClient phisixClient = target.proxy(PhisixClient.class);

		Stocks actual = phisixClient.getStockByDate("SM", "2024-07-10");

		assertEquals(1, actual.getStocks().size());
		Stock stock = actual.getStocks().get(0);
		assertEquals("SM", stock.getSymbol());
		assertEquals(new BigDecimal("846.50"), stock.getPrice().getAmount());
		assertEquals(211060, stock.getVolume());
	}
}
