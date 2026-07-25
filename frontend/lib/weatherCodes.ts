import {
  IconCloud,
  IconCloudFog,
  IconCloudRain,
  IconCloudSnow,
  IconCloudStorm,
  IconMist,
  IconQuestionMark,
  IconSnowflake,
  IconSun,
  type Icon,
} from "@tabler/icons-react";

// The backend passes Open-Meteo's raw WMO weather-interpretation code through untouched
// (docs/API.md: "mapping it to icon/text is a frontend concern"). This is that mapping:
// one entry per documented code → a human label and a Tabler icon, reused by the current
// hero, hourly strip, daily list, and favourite cards.

export interface WeatherDescription {
  label: string;
  Icon: Icon;
}

const WEATHER_CODES: Record<number, WeatherDescription> = {
  0: { label: "Clear sky", Icon: IconSun },
  1: { label: "Mainly clear", Icon: IconSun },
  2: { label: "Partly cloudy", Icon: IconCloud },
  3: { label: "Overcast", Icon: IconCloud },

  45: { label: "Fog", Icon: IconCloudFog },
  48: { label: "Depositing rime fog", Icon: IconCloudFog },

  51: { label: "Light drizzle", Icon: IconMist },
  53: { label: "Moderate drizzle", Icon: IconMist },
  55: { label: "Dense drizzle", Icon: IconMist },
  56: { label: "Light freezing drizzle", Icon: IconMist },
  57: { label: "Dense freezing drizzle", Icon: IconMist },

  61: { label: "Slight rain", Icon: IconCloudRain },
  63: { label: "Moderate rain", Icon: IconCloudRain },
  65: { label: "Heavy rain", Icon: IconCloudRain },
  66: { label: "Light freezing rain", Icon: IconCloudRain },
  67: { label: "Heavy freezing rain", Icon: IconCloudRain },

  71: { label: "Slight snow", Icon: IconCloudSnow },
  73: { label: "Moderate snow", Icon: IconCloudSnow },
  75: { label: "Heavy snow", Icon: IconCloudSnow },
  77: { label: "Snow grains", Icon: IconSnowflake },

  80: { label: "Slight rain showers", Icon: IconCloudRain },
  81: { label: "Moderate rain showers", Icon: IconCloudRain },
  82: { label: "Violent rain showers", Icon: IconCloudRain },
  85: { label: "Slight snow showers", Icon: IconCloudSnow },
  86: { label: "Heavy snow showers", Icon: IconCloudSnow },

  95: { label: "Thunderstorm", Icon: IconCloudStorm },
  96: { label: "Thunderstorm with slight hail", Icon: IconCloudStorm },
  99: { label: "Thunderstorm with heavy hail", Icon: IconCloudStorm },
};

const UNKNOWN: WeatherDescription = { label: "Unknown", Icon: IconQuestionMark };

/** Never throws: an unrecognised code degrades to a neutral "Unknown" description. */
export function describeWeatherCode(code: number): WeatherDescription {
  return WEATHER_CODES[code] ?? UNKNOWN;
}
