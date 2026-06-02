import LoggedIn from "@/app/LoggedIn";
import LoggedOut from "@/app/LoggedOut";
import { getUserServer } from "@/app/_lib/homePageRouter";

export default async function Home() {
  const user = await getUserServer();

  if (user) {
    return <LoggedIn />;
  } else {
    return <LoggedOut />;
  }
}
