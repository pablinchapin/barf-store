package com.barfstore.common.formatter;

public final class MessageFormatter {

  private MessageFormatter() {
    throw new UnsupportedOperationException("Utility class");
  }

  public static String format(String template, Object... args) {

    if (template == null || args == null || args.length == 0) {
      return template;
    }

    StringBuilder builder = new StringBuilder();

    int templateIndex = 0;
    int argIndex = 0;

    while (templateIndex < template.length()) {

      int placeholderIndex = template.indexOf("{}", templateIndex);

      if (placeholderIndex == -1) {
        builder.append(template.substring(templateIndex));
        break;
      }

      builder.append(template, templateIndex, placeholderIndex);

      if (argIndex < args.length) {
        builder.append(String.valueOf(args[argIndex++]));
      } else {
        builder.append("{}");
      }

      templateIndex = placeholderIndex + 2;
    }

    return builder.toString();
  }
}
