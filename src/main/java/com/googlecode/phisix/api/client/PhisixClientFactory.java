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

import org.jboss.resteasy.client.jaxrs.ResteasyClientBuilder;
import org.jboss.resteasy.client.jaxrs.ResteasyWebTarget;
import org.jboss.resteasy.client.jaxrs.engines.URLConnectionEngine;

import com.googlecode.phisix.api.ext.StocksProvider;

/**
 * Connects to another phisix server, which provides past prices when this one
 * isn't running on App Engine.
 */
public final class PhisixClientFactory {

	static final String DEFAULT_URL = "https://phisix-api2.appspot.com";
	private static final String URL_VARIABLE = "PHISIX_HISTORY_URL";

	private PhisixClientFactory() {
	}

	public static PhisixClient create() {
		return create(urlOrDefault(System.getenv(URL_VARIABLE)));
	}

	static PhisixClient create(String url) {
		ResteasyWebTarget target = (ResteasyWebTarget) ((ResteasyClientBuilder) ResteasyClientBuilder.newBuilder())
				.httpEngine(new URLConnectionEngine())
				.register(StocksProvider.class)
				.build()
				.target(url);
		return target.proxy(PhisixClient.class);
	}

	static String urlOrDefault(String url) {
		return url == null || url.isBlank() ? DEFAULT_URL : url.strip();
	}
}
