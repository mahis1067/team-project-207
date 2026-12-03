package entities.users;

/** Currencies supported by ExchangeRate-API. */
public enum CurrencyType {
  AED("UAE Dirham"),
  AFN("Afghan Afghani"),
  ALL("Albanian Lek"),
  AMD("Armenian Dram"),
  ANG("Netherlands Antillian Guilder"),
  AOA("Angolan Kwanza"),
  ARS("Argentine Peso"),
  AUD("Australian Dollar"),
  AWG("Aruban Florin"),
  AZN("Azerbaijani Manat"),
  BAM("Bosnia and Herzegovina Mark"),
  BBD("Barbados Dollar"),
  BDT("Bangladeshi Taka"),
  BGN("Bulgarian Lev"),
  BHD("Bahraini Dinar"),
  BIF("Burundian Franc"),
  BMD("Bermudian Dollar"),
  BND("Brunei Dollar"),
  BOB("Bolivian Boliviano"),
  BRL("Brazilian Real"),
  BSD("Bahamian Dollar"),
  BTN("Bhutanese Ngultrum"),
  BWP("Botswana Pula"),
  BYN("Belarusian Ruble"),
  BZD("Belize Dollar"),
  CAD("Canadian Dollar"),
  CDF("Congolese Franc"),
  CHF("Swiss Franc"),
  CLF("Chilean Unidad de Fomento"),
  CLP("Chilean Peso"),
  CNH("Offshore Chinese Renminbi"),
  CNY("Chinese Renminbi"),
  COP("Colombian Peso"),
  CRC("Costa Rican Colon"),
  CUP("Cuban Peso"),
  CVE("Cape Verdean Escudo"),
  CZK("Czech Koruna"),
  DJF("Djiboutian Franc"),
  DKK("Danish Krone"),
  DOP("Dominican Peso"),
  DZD("Algerian Dinar"),
  EGP("Egyptian Pound"),
  ERN("Eritrean Nakfa"),
  ETB("Ethiopian Birr"),
  EUR("Euro"),
  FJD("Fiji Dollar"),
  FKP("Falkland Islands Pound"),
  FOK("Faroese Krona"),
  GBP("Pound Sterling"),
  GEL("Georgian Lari"),
  GGP("Guernsey Pound"),
  GHS("Ghanaian Cedi"),
  GIP("Gibraltar Pound"),
  GMD("Gambian Dalasi"),
  GNF("Guinean Franc"),
  GTQ("Guatemalan Quetzal"),
  GYD("Guyanese Dollar"),
  HKD("Hong Kong Dollar"),
  HNL("Honduran Lempira"),
  HRK("Croatian Kuna"),
  HTG("Haitian Gourde"),
  HUF("Hungarian Forint"),
  IDR("Indonesian Rupiah"),
  ILS("Israeli New Shekel"),
  IMP("Manx Pound"),
  INR("Indian Rupee"),
  IQD("Iraqi Dinar"),
  ISK("Icelandic Krona"),
  JEP("Jersey Pound"),
  JMD("Jamaican Dollar"),
  JOD("Jordanian Dinar"),
  JPY("Japanese Yen"),
  KES("Kenyan Shilling"),
  KGS("Kyrgyzstani Som"),
  KHR("Cambodian Riel"),
  KID("Kiribati Dollar"),
  KMF("Comorian Franc"),
  KRW("South Korean Won"),
  KWD("Kuwaiti Dinar"),
  KYD("Cayman Islands Dollar"),
  KZT("Kazakhstani Tenge"),
  LAK("Lao Kip"),
  LBP("Lebanese Pound"),
  LKR("Sri Lankan Rupee"),
  LRD("Liberian Dollar"),
  LSL("Lesotho Loti"),
  LYD("Libyan Dinar"),
  MAD("Moroccan Dirham"),
  MDL("Moldovan Leu"),
  MGA("Malagasy Ariary"),
  MKD("Macedonian Denar"),
  MMK("Burmese Kyat"),
  MNT("Mongolian Togrog"),
  MOP("Macanese Pataca"),
  MRU("Mauritanian Ouguiya"),
  MUR("Mauritian Rupee"),
  MVR("Maldivian Rufiyaa"),
  MWK("Malawian Kwacha"),
  MXN("Mexican Peso"),
  MYR("Malaysian Ringgit"),
  MZN("Mozambican Metical"),
  NAD("Namibian Dollar"),
  NGN("Nigerian Naira"),
  NIO("Nicaraguan Cordoba"),
  NOK("Norwegian Krone"),
  NPR("Nepalese Rupee"),
  NZD("New Zealand Dollar"),
  OMR("Omani Rial"),
  PAB("Panamanian Balboa"),
  PEN("Peruvian Sol"),
  PGK("Papua New Guinean Kina"),
  PHP("Philippine Peso"),
  PKR("Pakistani Rupee"),
  PLN("Polish Zloty"),
  PYG("Paraguayan Guarani"),
  QAR("Qatari Riyal"),
  RON("Romanian Leu"),
  RSD("Serbian Dinar"),
  RUB("Russian Ruble"),
  RWF("Rwandan Franc"),
  SAR("Saudi Riyal"),
  SBD("Solomon Islands Dollar"),
  SCR("Seychellois Rupee"),
  SDG("Sudanese Pound"),
  SEK("Swedish Krona"),
  SGD("Singapore Dollar"),
  SHP("Saint Helena Pound"),
  SLE("Sierra Leonean Leone"),
  SOS("Somali Shilling"),
  SRD("Surinamese Dollar"),
  SSP("South Sudanese Pound"),
  STN("Sao Tome and Principe Dobra"),
  SYP("Syrian Pound"),
  SZL("Eswatini Lilangeni"),
  THB("Thai Baht"),
  TJS("Tajikistani Somoni"),
  TMT("Turkmenistan Manat"),
  TND("Tunisian Dinar"),
  TOP("Tongan Paanga"),
  TRY("Turkish Lira"),
  TTD("Trinidad and Tobago Dollar"),
  TVD("Tuvaluan Dollar"),
  TWD("New Taiwan Dollar"),
  TZS("Tanzanian Shilling"),
  UAH("Ukrainian Hryvnia"),
  UGX("Ugandan Shilling"),
  USD("United States Dollar"),
  UYU("Uruguayan Peso"),
  UZS("Uzbekistani Som"),
  VES("Venezuelan Bolivar Soberano"),
  VND("Vietnamese Dong"),
  VUV("Vanuatu Vatu"),
  WST("Samoan Tala"),
  XAF("Central African CFA Franc"),
  XCD("East Caribbean Dollar"),
  XDR("Special Drawing Rights"),
  XOF("West African CFA Franc"),
  XPF("CFP Franc"),
  YER("Yemeni Rial"),
  ZAR("South African Rand"),
  ZMW("Zambian Kwacha"),
  ZWL("Zimbabwean Dollar");

  private final String displayName;

  CurrencyType(String displayName) {
    this.displayName = displayName;
  }

  /** Returns the ISO 4217 code used by ExchangeRate-API. */
  public String getCode() {
    return name();
  }

  /**
   * Formats an amount with this currency's symbol and ISO code.
   *
   * @param amount the amount to format
   * @return the formatted amount, including the ISO code
   */
  public String formatAmount(double amount) {
    String amountText = String.format(java.util.Locale.ROOT, "%,.2f", amount);
    String symbol;
    try {
      symbol = java.util.Currency.getInstance(getCode()).getSymbol(java.util.Locale.US);
    } catch (IllegalArgumentException exception) {
      symbol = getCode();
    }

    if (symbol == null || symbol.isBlank() || symbol.equals(getCode())) {
      return amountText + " " + getCode();
    }
    return symbol + amountText + " " + getCode();
  }

  @Override
  public String toString() {
    return name() + " - " + displayName;
  }

  /** Parses a stored ISO 4217 code. */
  public static CurrencyType fromCode(String code) {
    if (code == null) {
      throw new IllegalArgumentException("Currency code cannot be null.");
    }
    try {
      return CurrencyType.valueOf(code.trim().toUpperCase(java.util.Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("Unsupported currency code: " + code, exception);
    }
  }
}
