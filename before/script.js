const performanceUrl = "https://www.youtube.com/watch?v=Je6GAFPEQMQ";

function getVideoId(link) {
  let url;
  try {
    url = new URL(link);
  } catch {
    return null;
  }
  const host = url.hostname;
  const parts = url.pathname.split("/");
  let id;
  if (host === "youtu.be") {
    id = parts[1];
  } else if (["youtube.com", "www.youtube.com", "m.youtube.com"].includes(host)) {
    if (url.pathname === "/watch") {
      id = url.searchParams.get("v");
    } else if (["shorts", "live", "embed"].includes(parts[1])) {
      id = parts[2];
    }
  }
  return id && /^[a-zA-Z0-9_-]{11}$/.test(id) ? id : null;
}

const videoId = getVideoId(performanceUrl);
if (videoId) {
  document.getElementById("band-player").src =
    "https://www.youtube-nocookie.com/embed/" + videoId;
  document.getElementById("youtube-link").href =
    "https://www.youtube.com/watch?v=" + videoId;
  document.getElementById("performance").hidden = false;
}
