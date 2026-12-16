using System.Windows;
using System.Windows.Threading;

namespace QuestWeaver.Desktop;

public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        bool smoke = e.Args.Contains("--smoke-test", StringComparer.Ordinal);
        var window = new MainWindow(smoke);
        MainWindow = window;
        window.Show();
        if (smoke)
        {
            Dispatcher.BeginInvoke(DispatcherPriority.ApplicationIdle, new Action(() =>
                Shutdown(window.RenderedDemo ? 0 : 1)));
        }
    }
}
